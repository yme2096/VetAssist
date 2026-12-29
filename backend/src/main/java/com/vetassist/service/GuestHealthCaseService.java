package com.vetassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.ai.AIService;
import com.vetassist.ai.EmergencyGuidance;
import com.vetassist.dto.AssessmentRequest;
import com.vetassist.dto.AssessmentResponse;
import com.vetassist.entity.GuestHealthCase;
import com.vetassist.repository.GuestHealthCaseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Short-lived guest cases use an unguessable bearer token; only its SHA-256 digest is stored. */
@Service
public class GuestHealthCaseService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private record RequestWindow(Instant start, int count) { }
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};
    private static final TypeReference<List<Map<String, String>>> MESSAGES = new TypeReference<>() {};
    private final GuestHealthCaseRepository cases;
    private final AssessmentService assessments;
    private final EmergencyDetector detector;
    private final KnowledgeRetrievalService knowledge;
    @org.springframework.beans.factory.annotation.Autowired private ClinicalReviewService clinical;
    private final AIService ai;
    private final ObjectMapper json;
    private final ConcurrentHashMap<String, RequestWindow> nonEmergencyStarts = new ConcurrentHashMap<>();
    private volatile Instant lastQuotaCleanup = Instant.now();
    private boolean demoMode = true;
    private boolean aiEnabled;
    private String aiProvider = "openai";

    public GuestHealthCaseService(GuestHealthCaseRepository cases, AssessmentService assessments,
            EmergencyDetector detector, KnowledgeRetrievalService knowledge, AIService ai, ObjectMapper json) {
        this.cases = cases; this.assessments = assessments; this.detector = detector;
        this.knowledge = knowledge; this.ai = ai; this.json = json;
    }
    @Value("${vetassist.demo-mode:true}") public void setDemoMode(boolean value) { demoMode = value; }
    @Value("${vetassist.ai-enabled:false}") public void setAiEnabled(boolean value) { aiEnabled = value; }
    @Value("${vetassist.ai-provider:openai}") public void setAiProvider(String value) { aiProvider = value; }

    @Transactional
    public Map<String, Object> create(AssessmentRequest request, boolean allowAiProcessing, String clientAddress) {
        return create(request,allowAiProcessing,clientAddress,null);
    }
    @Transactional public Map<String,Object> create(AssessmentRequest request, boolean allowAiProcessing, String clientAddress, String suppliedToken) {
        validate(request);
        String token = suppliedToken==null?newToken():checkedToken(suppliedToken);
        Instant now = Instant.now();
        List<EmergencyDetector.Trigger> triggers = detector.triggeredObservations(request);
        boolean emergency = !triggers.isEmpty();
        if (!emergency) enforceNonEmergencyStartLimit(clientAddress);
        Map<String, Object> result = initialResult(request, allowAiProcessing, emergency, triggers);
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("FARMER", initialObservation(request), now));
        GuestHealthCase guest = new GuestHealthCase();
        guest.sessionHash = hash(token);
        guest.assessmentJson = write(request); guest.resultJson = write(result); guest.messagesJson = write(messages);
        guest.emergency = emergency; guest.createdAt = now; guest.updatedAt = now;
        guest.expiresAt = now.plus(emergency ? 7 : 1, ChronoUnit.DAYS);
        cases.save(guest);
        Map<String, Object> response = view(guest);
        response.put("sessionToken", token);
        return response;
    }

    private String checkedToken(String token) {
        if(token==null || !token.matches("[A-Za-z0-9_-]{43}")) throw new IllegalArgumentException("Invalid request token");
        return token;
    }
    @Transactional(readOnly=true)
    public Optional<Map<String,Object>> existingSubmission(String token) {
        if(token==null) return Optional.empty();
        return cases.findBySessionHashAndExpiresAtAfter(hash(checkedToken(token)),Instant.now())
                .filter(c->c.linkedAssessment==null)
                .map(c->{Map<String,Object> response=view(c);response.put("sessionToken",token);return response;});
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID id, String token) { return view(requireCase(id, token)); }

    @Transactional
    public Map<String, Object> message(UUID id, String token, String text) {
        return message(id,token,text,null);
    }
    @Transactional
    public Map<String, Object> message(UUID id, String token, String text, String key) {
        String body = text == null ? "" : text.trim();
        if (body.isEmpty() || body.length() > 1000) throw new IllegalArgumentException("Message must be 1–1000 characters");
        GuestHealthCase guest = requireCase(id, token, true);
        if(key!=null) {
            SubmissionKeys.validate(key);
            if(readList(guest.messagesJson).stream().anyMatch(m->key.equals(m.get("requestKey")))) return view(guest);
        }
        AssessmentRequest prior = read(guest.assessmentJson, AssessmentRequest.class);
        AssessmentRequest updated = com.vetassist.ai.EmergencyContext.withObservation(prior, body);
        List<EmergencyDetector.Trigger> triggers = detector.caseTriggers(com.vetassist.ai.EmergencyContext.forScreening(prior,updated,body), readMap(guest.resultJson));
        boolean emergencyNow = !triggers.isEmpty();
        // Screen the new message before enforcing the non-emergency registration gate.
        if (!guest.emergency && !emergencyNow) {
            return Map.of("registrationRequired", true,
                    "message", "Sign in or create an account to continue this non-emergency case. Your guest case is kept for 24 hours.");
        }
        Instant now = Instant.now();
        List<Map<String, String>> conversation = readList(guest.messagesJson);
        Map<String,String> entry=new LinkedHashMap<>(message("FARMER",body,now));
        if(key!=null) entry.put("requestKey",key);
        conversation.add(entry);
        Map<String, Object> result = EmergencyGuidance.forAssessment(updated, triggers);
        result.put("conversationIntent", com.vetassist.ai.EmergencyContext.intent(body));
        result.put("guidanceFocus", com.vetassist.ai.EmergencyContext.focus(com.vetassist.ai.EmergencyContext.intent(body)));
        String acknowledgement = com.vetassist.ai.EmergencyContext.followUp(updated,body,triggers);
        conversation.add(message("ASSISTANT", acknowledgement, now));
        guest.assessmentJson = write(updated); guest.resultJson = write(result); guest.messagesJson = write(conversation);
        if (!guest.emergency) guest.expiresAt = now.plus(7, ChronoUnit.DAYS);
        guest.emergency = true; guest.updatedAt = now;
        cases.save(guest);
        return view(guest);
    }

    @Transactional(readOnly = true)
    public Map<String,Object> emergencyQuestions(UUID id,String token,boolean consent) {
        GuestHealthCase guest=requireCase(id,token);
        if(!guest.emergency) throw new IllegalArgumentException("Emergency case required");
        AssessmentRequest request=read(guest.assessmentJson,AssessmentRequest.class);
        var triggers=detector.caseTriggers(request,readMap(guest.resultJson));
        List<String> history=readList(guest.messagesJson).stream().filter(m->"FARMER".equals(m.get("sender")))
            .map(m->com.vetassist.ai.EmergencyContext.observationText(m.get("body")))
            .filter(v->!v.isBlank()).skip(Math.max(0,readList(guest.messagesJson).size()/2-6)).limit(6).toList();
        return EmergencyConversationQuestions.select("guest:"+id,request,triggers,history,ai,
            EmergencyConversationQuestions.configured(demoMode,aiEnabled,aiProvider),consent);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> reviewedPrecautions(UUID id, String token) {
        GuestHealthCase guest = requireCase(id, token);
        if (!guest.emergency) throw new IllegalArgumentException("Emergency case required");
        AssessmentRequest request = read(guest.assessmentJson, AssessmentRequest.class);
        List<Map<String,Object>> recommendations=new ArrayList<>();
        List<String> precautions=new ArrayList<>();
        List<Map<String,String>> sources=new ArrayList<>();
        for(EmergencyDetector.Trigger trigger:clinical == null ? List.<EmergencyDetector.Trigger>of() : detector.caseTriggers(request,readMap(guest.resultJson))) {
            Map<String,Object> approved=clinical.precautions(trigger.key(),request.animalType(),request.language());
            recommendations.addAll((List<Map<String,Object>>)approved.get("recommendations"));
            precautions.addAll((List<String>)approved.get("precautions"));
            sources.addAll((List<Map<String,String>>)approved.get("sources"));
        }
        return Map.of("recommendations",recommendations.stream().distinct().toList(),"precautions",precautions.stream().distinct().toList(),"sources",sources.stream().distinct().toList());
    }

    @Transactional
    public Map<String, Object> claim(UUID id, String token, Long animalId) {
        // Serialize claim with other claims and updates so the guest token is consumed only once.
        var farmer = assessments.currentFarmer();
        if (animalId == null) throw new IllegalArgumentException("Select an animal before saving");
        GuestHealthCase guest = requireCase(id, token, true, true);
        if (guest.linkedAssessment != null) {
            if (guest.claimedOwner != null && Objects.equals(guest.claimedOwner.getId(), farmer.id)
                    && guest.linkedAnimal != null && Objects.equals(guest.linkedAnimal.getId(), animalId))
                return Map.of("assessmentId", guest.linkedAssessment.getId(), "alreadyClaimed", true);
            throw new org.springframework.security.access.AccessDeniedException("Guest case already claimed");
        }
        AssessmentRequest request = read(guest.assessmentJson, AssessmentRequest.class);
        Map<String, Object> result = readMap(guest.resultJson);
        AssessmentResponse assessment = assessments.createFromGuest(request, result, animalId, readList(guest.messagesJson));
        guest.linkedAssessment = assessments.reference(assessment.id());
        guest.linkedAnimal = animalId == null ? null : assessments.ownedAnimalReference(animalId);
        guest.claimedOwner = assessments.currentFarmer();
        guest.updatedAt = Instant.now();
        cases.save(guest);
        return Map.of("assessmentId", assessment.id(), "alreadyClaimed", false);
    }

    @Scheduled(cron = "0 23 * * * *")
    @Transactional public void removeExpired() { cases.deleteAllByExpiresAtBefore(Instant.now()); }

    private Map<String, Object> initialResult(AssessmentRequest request, boolean consent, boolean emergency,
            List<EmergencyDetector.Trigger> triggers) {
        if (emergency) return EmergencyGuidance.forAssessment(request, triggers);
        if (demoMode) return safeAcknowledgement(request, "DEMO_RULE_BASED");
        boolean configured = aiEnabled && List.of("openai", "groq", "ollama").contains(aiProvider.toLowerCase(Locale.ROOT));
        if (!configured) return safeAcknowledgement(request, "AI_NOT_CONFIGURED");
        if (!consent) return safeAcknowledgement(request, "AI_CONSENT_REQUIRED");
        List<Map<String, String>> sources = knowledge.retrieve(request);
        if (sources.isEmpty()) return ObservationSupport.select(ai, request, List.of());
        Map<String, Object> generated = ai.analyze(request, false, sources, null, null);
        return new LinkedHashMap<>(generated);
    }

    private Map<String, Object> safeAcknowledgement(AssessmentRequest request, String mode) {
        boolean te = "te".equalsIgnoreCase(request.language());
        String observations = initialObservation(request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serviceMode", mode); result.put("language", te ? "te" : "en");
        result.put("riskLevel", Boolean.TRUE.equals(request.gettingWorse()) ? "HIGH" : "MODERATE");
        result.put("vetRecommendation", Boolean.TRUE.equals(request.gettingWorse()) ? "URGENT" : "RECOMMENDED");
        result.put("summary", (te ? "మీరు తెలిపిన వివరాలు: " : "You reported: ") + observations + (te
                ? ". ఈ సందేశం కారణాన్ని నిర్ధారించదు. లక్షణాలు కొనసాగితే లేదా తీవ్రమైతే పశువైద్యుడిని సంప్రదించండి."
                : ". This does not identify a cause. Contact a veterinarian if signs persist or worsen."));
        result.put("followUpQuestions", List.of(te ? "ఇది ఎప్పుడు మొదలైంది? పరిస్థితి మారుతోందా?"
                : "When did this begin, and has the animal's condition changed?"));
        result.put("observationsToTellVeterinarian", List.of(observations));
        result.put("dataSources", List.of());
        result.put("disclaimer", te ? "ఇది నిర్ధారణ లేదా చికిత్స కాదు." : "This is not a diagnosis or treatment.");
        return result;
    }

    private void enforceNonEmergencyStartLimit(String address) {
        Instant now = Instant.now();
        String key = address == null || address.isBlank() ? "unknown" : address;
        RequestWindow current = nonEmergencyStarts.compute(key, (k, w) -> w == null || w.start().plus(1, ChronoUnit.HOURS).isBefore(now)
                ? new RequestWindow(now, 1) : new RequestWindow(w.start(), w.count() + 1));
        if (now.isAfter(lastQuotaCleanup.plus(5, ChronoUnit.MINUTES))) synchronized (this) {
            if (now.isAfter(lastQuotaCleanup.plus(5, ChronoUnit.MINUTES))) {
                nonEmergencyStarts.entrySet().removeIf(e -> e.getValue().start().plus(1, ChronoUnit.HOURS).isBefore(now));
                lastQuotaCleanup = now;
            }
        }
        if (current.count() > 12) throw new GuestCaseRateLimitException();
    }

    private void validate(AssessmentRequest r) {
        if (r == null || r.animalType() == null || r.animalType().isBlank() || r.animalType().length() > 60)
            throw new IllegalArgumentException("Choose an animal species");
        if ((r.symptoms() == null || r.symptoms().isEmpty()) && (r.description() == null || r.description().isBlank()))
            throw new IllegalArgumentException("Choose a sign or describe what you observe");
        if (r.description() != null && r.description().length() > 3000) throw new IllegalArgumentException("Observation is too long");
        if (r.symptoms() != null && r.symptoms().size() > 30) throw new IllegalArgumentException("Too many symptoms were selected");
    }
    private GuestHealthCase requireCase(UUID id, String token) {
        return requireCase(id, token, false);
    }
    private GuestHealthCase requireCase(UUID id, String token, boolean lock) {
        return requireCase(id, token, lock, false);
    }
    private GuestHealthCase requireCase(UUID id, String token, boolean lock, boolean allowClaimed) {
        if (token == null || token.length() < 32) throw new org.springframework.security.access.AccessDeniedException("Guest session required");
        GuestHealthCase c = (lock ? cases.findLockedByIdAndSessionHashAndExpiresAtAfter(id, hash(token), Instant.now())
                : cases.findByIdAndSessionHashAndExpiresAtAfter(id, hash(token), Instant.now()))
                .orElseThrow(() -> new NoSuchElementException("Guest case is unavailable or expired"));
        if (!allowClaimed && c.linkedAssessment != null) throw new org.springframework.security.access.AccessDeniedException("Guest case has been saved to the farmer account");
        return c;
    }
    private Map<String, Object> view(GuestHealthCase c) {
        Map<String, Object> result = readMap(c.resultJson);
        Map<String, Object> response = new LinkedHashMap<>(); response.put("id", c.id); response.put("emergency", c.emergency);
        response.put("assessment", readMap(c.assessmentJson)); response.put("result", result);
        response.put("messages", readList(c.messagesJson)); response.put("expiresAt", c.expiresAt);
        response.put("registrationRequired", !c.emergency); return response;
    }
    private String initialObservation(AssessmentRequest r) {
        return AssessmentObservationFormatter.format(r);
    }
    private Map<String, String> message(String sender, String body, Instant at) { return Map.of("sender", sender, "body", body, "createdAt", at.toString()); }
    private String newToken() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception ex) { throw new IllegalStateException("Guest session hashing is unavailable"); }
    }
    private String write(Object value) { try { return json.writeValueAsString(value); } catch (Exception ex) { throw new IllegalStateException("Could not save guest case"); } }
    private <T> T read(String value, Class<T> type) { try { return json.readValue(value, type); } catch (Exception ex) { throw new IllegalStateException("Guest case could not be read"); } }
    private Map<String, Object> readMap(String value) { try { return json.readValue(value, MAP); } catch (Exception ex) { throw new IllegalStateException("Guest case could not be read"); } }
    private List<Map<String, String>> readList(String value) { try { return json.readValue(value, MESSAGES); } catch (Exception ex) { throw new IllegalStateException("Guest conversation could not be read"); } }
}
