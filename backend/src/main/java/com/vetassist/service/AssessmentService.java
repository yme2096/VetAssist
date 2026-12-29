package com.vetassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.ai.AIService;
import com.vetassist.ai.EmergencyGuidance;
import com.vetassist.dto.AssessmentRequest;
import com.vetassist.dto.AssessmentResponse;
import com.vetassist.entity.HealthAssessment;
import com.vetassist.repository.HealthAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AssessmentService {
    private final HealthAssessmentRepository repo;
    @org.springframework.beans.factory.annotation.Autowired private ClinicalReviewService clinical;
    @org.springframework.beans.factory.annotation.Autowired private com.vetassist.repository.PrescriptionRepository prescriptions;
    private final AIService ai;
    private final EmergencyDetector detector;
    private final ObjectMapper json;
    private final com.vetassist.repository.AppUserRepository users;
    private final KnowledgeRetrievalService knowledge;
    private final EmergencyEscalationService emergencies;
    private final com.vetassist.repository.AnimalRepository animals;
    private final com.vetassist.repository.HealthAssessmentMessageRepository messagesRepo;
    private boolean demoMode = true;
    private boolean aiEnabled;
    private String aiProvider = "openai";

    public AssessmentService(HealthAssessmentRepository repo, AIService ai, EmergencyDetector detector,
            ObjectMapper json, com.vetassist.repository.AppUserRepository users,
            KnowledgeRetrievalService knowledge, EmergencyEscalationService emergencies,
            com.vetassist.repository.AnimalRepository animals,
            com.vetassist.repository.HealthAssessmentMessageRepository messagesRepo) {
        this.repo = repo; this.ai = ai; this.detector = detector; this.json = json; this.users = users;
        this.knowledge = knowledge; this.emergencies = emergencies; this.animals = animals; this.messagesRepo = messagesRepo;
    }

    @org.springframework.beans.factory.annotation.Value("${vetassist.demo-mode:true}")
    public void setDemoMode(boolean value) { demoMode = value; }
    @org.springframework.beans.factory.annotation.Value("${vetassist.ai-enabled:false}")
    public void setAiEnabled(boolean value) { aiEnabled = value; }
    @org.springframework.beans.factory.annotation.Value("${vetassist.ai-provider:openai}")
    public void setAiProvider(String value) { aiProvider = value; }

    private com.vetassist.entity.AppUser current() {
        String email = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return users.findByEmail(email).orElseThrow(() -> new NoSuchElementException("User not found"));
    }

    @Transactional(readOnly = true) public com.vetassist.entity.AppUser currentFarmer() {
        com.vetassist.entity.AppUser owner = current();
        if (owner.role != com.vetassist.entity.UserRole.FARMER)
            throw new org.springframework.security.access.AccessDeniedException("Farmer account required");
        return owner;
    }
    @Transactional(readOnly = true) public HealthAssessment reference(Long id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Assessment not found"));
    }
    @Transactional(readOnly = true) public com.vetassist.entity.Animal ownedAnimalReference(Long id) {
        com.vetassist.entity.AppUser owner = currentFarmer();
        return animals.findByIdAndOwner_Id(id, owner.id).orElseThrow(() -> new NoSuchElementException("Animal not found"));
    }

    @Transactional public AssessmentResponse create(AssessmentRequest request) { return create(request, null, null); }

    @Transactional public AssessmentResponse create(AssessmentRequest request, byte[] image, String imageType) { return createInternal(request,image,imageType,null); }
    @Transactional public synchronized AssessmentResponse createOnce(AssessmentRequest request, byte[] image, String imageType, String key) {
        if(key==null || key.isBlank()) return createInternal(request,image,imageType,null);
        try { if(!UUID.fromString(key).toString().equals(key)) throw new IllegalArgumentException(); }
        catch(IllegalArgumentException e){ throw new IllegalArgumentException("Invalid submission key"); }
        var existing=repo.findByOwner_IdAndSubmissionKey(currentFarmer().id,key);
        return existing.isPresent()?to(existing.get()):createInternal(request,image,imageType,key);
    }

    private AssessmentResponse createInternal(AssessmentRequest request, byte[] image, String imageType, String key) {
        HealthAssessment assessment = new HealthAssessment();
        assessment.owner = currentFarmer();
        assessment.submissionKey = key;
        if (request.animalId() != null) assessment.animal = animals
                .findByIdAndOwner_Id(request.animalId(), assessment.owner.id)
                .orElseThrow(() -> new NoSuchElementException("Animal not found"));
        if(assessment.animal!=null) {
            var a=assessment.animal;
            request=new AssessmentRequest(a.animalType,a.name,a.breed,a.age,a.sex,request.symptoms(),request.description(),
                    request.duration(),request.eatingStatus(),request.drinkingStatus(),request.standingNormally(),request.breathingNormal(),
                    request.temperature(),request.gettingWorse(),request.otherAnimalsAffected(),request.language(),a.id,request.allowAiProcessing());
        }
        List<EmergencyDetector.Trigger> triggers = detector.triggeredObservations(request);
        boolean emergency = !triggers.isEmpty();
        // Screening never waits for retrieval or an external provider.
        Map<String,Object> result;
        if(emergency) result=EmergencyGuidance.forAssessment(request,triggers);
        else if(demoMode || !aiEnabled) result=ai.analyze(request,false,List.of(),imageType,image);
        else if(!Boolean.TRUE.equals(request.allowAiProcessing())) {
            result=noFollowUpGuidance(request,"AI_CONSENT_REQUIRED");
        }
        else {
            List<Map<String,String>> sources=knowledge.retrieve(request);
            result=image==null&&sources.isEmpty()?ObservationSupport.select(ai,request,authorizedHistory(assessment,List.of()))
                    :image==null?ai.analyzeWithHistory(request,false,sources,authorizedHistory(assessment,List.of()))
                    :ai.analyze(request,false,sources,imageType,image);
        }
        if (!emergency && !ObservationSupport.grounded(result)) {
            result = new LinkedHashMap<>(result);
            result.put("summary", ObservationSupport.reply(request, request.description()));
            result.put("observationsToTellVeterinarian", List.of(initialObservation(request)));
        }
        if (emergency && image != null) result.put("imageAnalysisStatus", "NOT_ANALYZED_EMERGENCY_BYPASS");
        assessment.animalName = request.animalName(); assessment.animalType = request.animalType();
        assessment.breed = request.breed(); assessment.age = request.age(); assessment.sex = request.sex();
        assessment.symptoms = request.symptoms() == null ? List.of() : request.symptoms();
        assessment.description = request.description(); assessment.duration = request.duration();
        assessment.eatingStatus = request.eatingStatus(); assessment.drinkingStatus = request.drinkingStatus();
        assessment.standingNormally = request.standingNormally(); assessment.breathingNormal = request.breathingNormal();
        assessment.temperature = request.temperature(); assessment.gettingWorse = request.gettingWorse();
        assessment.otherAnimalsAffected = request.otherAnimalsAffected();
        assessment.language = "te".equalsIgnoreCase(request.language()) ? "te" : "en";
        assessment.caseStatus = emergency ? "AWAITING_VETERINARIAN" : "ONGOING";
        assessment.imageData = image; assessment.imageContentType = imageType; assessment.emergency = emergency;
        assessment.riskLevel = (String) result.get("riskLevel");
        assessment.vetRecommendation = (String) result.get("vetRecommendation");
        try { assessment.aiResult = json.writeValueAsString(result); }
        catch (Exception ex) { throw new IllegalStateException("Could not prepare safe guidance"); }
        HealthAssessment saved = repo.save(assessment);
        saveMessage(saved, "FARMER", initialObservation(request));
        if (emergency) emergencies.detected(saved);
        return to(saved);
    }

    /** Save an explicitly claimed guest case without re-running AI or changing its original result. */
    @Transactional public AssessmentResponse createFromGuest(AssessmentRequest request, Map<String, Object> priorResult,
            Long animalId, List<Map<String, String>> conversation) {
        com.vetassist.entity.AppUser owner = currentFarmer();
        List<EmergencyDetector.Trigger> triggers = detector.caseTriggers(request, priorResult);
        boolean emergency = !triggers.isEmpty();
        Map<String, Object> result = emergency ? EmergencyGuidance.forAssessment(request, triggers)
                : new LinkedHashMap<>(priorResult);
        HealthAssessment assessment = new HealthAssessment();
        assessment.owner = owner;
        if (animalId != null) assessment.animal = animals.findByIdAndOwner_Id(animalId, owner.id)
                .orElseThrow(() -> new NoSuchElementException("Animal not found"));
        if (assessment.animal != null && !assessment.animal.animalType.equalsIgnoreCase(request.animalType().trim()))
            throw new IllegalArgumentException("Choose an animal of the reported species");
        assessment.animalName = assessment.animal == null ? request.animalName() : assessment.animal.name;
        assessment.animalType = request.animalType();
        assessment.breed = request.breed(); assessment.age = request.age(); assessment.sex = request.sex();
        assessment.symptoms = request.symptoms() == null ? List.of() : request.symptoms();
        assessment.description = request.description(); assessment.duration = request.duration();
        assessment.eatingStatus = request.eatingStatus(); assessment.drinkingStatus = request.drinkingStatus();
        assessment.standingNormally = request.standingNormally(); assessment.breathingNormal = request.breathingNormal();
        assessment.temperature = request.temperature(); assessment.gettingWorse = request.gettingWorse();
        assessment.otherAnimalsAffected = request.otherAnimalsAffected();
        assessment.language = "te".equalsIgnoreCase(request.language()) ? "te" : "en";
        assessment.caseStatus = emergency ? "AWAITING_VETERINARIAN" : "ONGOING";
        assessment.emergency = emergency;
        assessment.riskLevel = Objects.toString(result.get("riskLevel"), emergency ? "EMERGENCY" : "MODERATE");
        assessment.vetRecommendation = Objects.toString(result.get("vetRecommendation"), "RECOMMENDED");
        try { assessment.aiResult = json.writeValueAsString(result); }
        catch (Exception ex) { throw new IllegalStateException("Could not prepare safe guidance"); }
        HealthAssessment saved = repo.save(assessment);
        if (conversation == null || conversation.isEmpty()) saveMessage(saved, "FARMER", initialObservation(request));
        else for (Map<String, String> message : conversation)
            if (message.get("sender") != null && message.get("body") != null)
                saveMessage(saved, message.get("sender"), message.get("body"));
        if (emergency) emergencies.detected(saved);
        return to(saved);
    }

    private Map<String,Object> readResult(HealthAssessment assessment) {
        try {
            Map<String,Object> result = json.readValue(assessment.aiResult, new TypeReference<>() {});
            // Prior releases cached optional advice. Clinical withdrawals must take effect on reopening a case.
            result.remove("additionalGuidance");
            return result;
        } catch (Exception ex) { throw new IllegalStateException("Saved health case could not be read"); }
    }

    /** Local approved guidance only. This path never calls AI or external retrieval. */
    @Transactional(readOnly = true)
    public Map<String,Object> reviewedPrecautions(Long id) {
        HealthAssessment a=repo.findByIdAndOwner_Id(id,current().id)
                .orElseThrow(() -> new NoSuchElementException("Assessment not found"));
        if(!Boolean.TRUE.equals(a.emergency)) throw new IllegalArgumentException("Emergency assessment required");
        AssessmentRequest request=new AssessmentRequest(a.animalType,a.animalName,a.breed,a.age,a.sex,a.symptoms,
                a.description,a.duration,a.eatingStatus,a.drinkingStatus,a.standingNormally,a.breathingNormal,
                a.temperature,a.gettingWorse,a.otherAnimalsAffected,a.language,a.animal==null?null:a.animal.getId());
        List<Map<String,Object>> recommendations=new ArrayList<>();
        List<String> text=new ArrayList<>();
        List<Map<String,String>> sources=new ArrayList<>();
        var triggers=detector.caseTriggers(request,readResult(a));
        if(com.vetassist.ai.EmergencyContext.deathReported(triggers))
            return Map.of("recommendations",List.of(),"precautions",List.of(),"sources",List.of());
        if(clinical!=null) for(EmergencyDetector.Trigger trigger:triggers) {
            Map<String,Object> approved=clinical.precautions(trigger.key(),request.animalType(),request.language());
            recommendations.addAll((List<Map<String,Object>>)approved.get("recommendations"));
            text.addAll((List<String>)approved.get("precautions"));
            sources.addAll((List<Map<String,String>>)approved.get("sources"));
        }
        return Map.of("recommendations",recommendations.stream().distinct().toList(),"precautions",text.stream().distinct().toList(),"sources",sources.stream().distinct().toList());
    }

    @Transactional(readOnly=true)
    public Map<String,Object> emergencyQuestions(Long id,boolean consent) {
        HealthAssessment a=repo.findByIdAndOwner_Id(id,current().id)
            .orElseThrow(()->new NoSuchElementException("Assessment not found"));
        if(!Boolean.TRUE.equals(a.emergency)) throw new IllegalArgumentException("Emergency case required");
        AssessmentRequest r=new AssessmentRequest(a.animalType,a.animalName,a.breed,a.age,a.sex,a.symptoms,
            a.description,a.duration,a.eatingStatus,a.drinkingStatus,a.standingNormally,a.breathingNormal,
            a.temperature,a.gettingWorse,a.otherAnimalsAffected,a.language,a.animal==null?null:a.animal.getId());
        if (com.vetassist.ai.EmergencyContext.deathReported(detector.caseTriggers(r,readResult(a))))
            return Map.of("serviceMode","NO_UNANSWERED_QUESTIONS","questions",List.of());
        List<String> history=authorizedHistory(a,messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(id)
            .stream().map(this::messageMap).toList());
        return EmergencyConversationQuestions.select("farmer:"+id,r,detector.caseTriggers(r,readResult(a)),history,ai,
            EmergencyConversationQuestions.configured(demoMode,aiEnabled,aiProvider),consent);
    }

    /** Called only after the emergency page has rendered its immediate deterministic warning. */
    @Transactional(readOnly = true)
    public Map<String, Object> emergencyExplanation(Long id, boolean allowAiProcessing) {
        HealthAssessment assessment = repo.findByIdAndOwner_Id(id, current().id)
                .orElseThrow(() -> new NoSuchElementException("Assessment not found"));
        if (!Boolean.TRUE.equals(assessment.emergency))
            throw new IllegalArgumentException("Additional emergency guidance is available only for emergency assessments");
        AssessmentRequest request = new AssessmentRequest(assessment.animalType, assessment.animalName,
                assessment.breed, assessment.age, assessment.sex, assessment.symptoms, assessment.description,
                assessment.duration, assessment.eatingStatus, assessment.drinkingStatus, assessment.standingNormally,
                assessment.breathingNormal, assessment.temperature, assessment.gettingWorse,
                assessment.otherAnimalsAffected, assessment.language,
                assessment.animal == null ? null : assessment.animal.getId());

        if (com.vetassist.ai.EmergencyContext.deathReported(detector.caseTriggers(request,readResult(assessment))))
            return Map.of("serviceMode","NO_UNANSWERED_QUESTIONS","riskLevel","EMERGENCY","vetRecommendation","EMERGENCY","dataSources",List.of());
        Map<String, Object> reviewedPrecautions = reviewedPrecautions(id);
        Map<String, Object> response = new LinkedHashMap<>();
        boolean configured = !demoMode && aiEnabled && List.of("openai", "ollama", "groq").contains(aiProvider.toLowerCase(Locale.ROOT));
        // Only published, verbatim recommendations may ground an emergency explanation.
        @SuppressWarnings("unchecked")
        List<Map<String,Object>> approved=(List<Map<String,Object>>)reviewedPrecautions.get("recommendations");
        List<Map<String,String>> sources=new ArrayList<>();
        if(configured && allowAiProcessing) for(var item:approved) {
            @SuppressWarnings("unchecked") List<String> urls=(List<String>)item.get("sources");
            for(String url:urls) sources.add(Map.of("title",Objects.toString(item.get("title")),"sourceUrl",url,
                "excerpt",item.get("instructions")+"\n"+item.get("contraindications")+"\n"+item.get("restrictions")));
        }
        response.put("serviceMode", !configured ? "AI_NOT_CONFIGURED"
                : !allowAiProcessing ? "AI_CONSENT_REQUIRED"
                : sources.isEmpty() ? "RAG_SOURCES_UNAVAILABLE" : "AI_PROVIDER_UNAVAILABLE");
        response.put("riskLevel", "EMERGENCY");
        response.put("vetRecommendation", "EMERGENCY");
        response.put("dataSources", sources.stream().map(s -> Map.of("title", s.get("title"),
                "sourceUrl", Objects.toString(s.get("sourceUrl"), ""))).toList());
        response.put("preventivePrecautions", reviewedPrecautions.get("precautions"));
        response.put("precautionSources", reviewedPrecautions.get("sources"));
        response.put("recommendations", approved);
        if (configured && allowAiProcessing && !sources.isEmpty()) {
            Map<String, Object> generated = ai.analyze(request, true, sources, null, null);
            String mode = Objects.toString(generated.get("serviceMode"), "");
            // Demo and unavailable adapter outputs are status only; never present them as live AI.
            if ("OPENAI_RAG".equals(mode) || "OLLAMA_RAG".equals(mode) || "GROQ_RAG".equals(mode)) {
                response.put("serviceMode", mode);
                response.put("additionalExplanation", generated.get("summary"));
                response.put("followUpQuestions", generated.get("followUpQuestions"));
            } else if ("AI_NOT_CONFIGURED".equals(mode) || "AI_PROVIDER_UNAVAILABLE".equals(mode)) {
                response.put("serviceMode", mode);
            }
        }
        return response;
    }

    @Transactional
    public Map<String, Object> addMessage(Long id, String text, boolean allowAiProcessing) {
        return addMessage(id,text,allowAiProcessing,null);
    }
    @Transactional
    public Map<String, Object> addMessage(Long id, String text, boolean allowAiProcessing, String key) {
        com.vetassist.entity.AppUser owner = currentFarmer();
        HealthAssessment assessment = repo.findByIdAndOwner_IdForUpdate(id, owner.id)
                .orElseThrow(() -> new NoSuchElementException("Health case not found"));
        if(key!=null) {
            SubmissionKeys.validate(key);
            if(messagesRepo.findByAssessment_IdAndSubmissionKey(id,key).isPresent()) {
                Map<String,Object> response=new LinkedHashMap<>();
                response.put("id",id);response.put("emergency",assessment.emergency);response.put("result",readResult(assessment));
                response.put("messages",messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(id).stream().map(this::messageMap).toList());
                response.put("emergencyEventId",emergencies.eventId(id));return response;
            }
        }
        String body = text == null ? "" : text.trim();
        if (body.isEmpty() || body.length() > 1000) throw new IllegalArgumentException("Message must be 1–1000 characters");
        AssessmentRequest request = new AssessmentRequest(assessment.animalType, assessment.animalName,
                assessment.breed, assessment.age, assessment.sex, assessment.symptoms, assessment.description,
                assessment.duration, assessment.eatingStatus, assessment.drinkingStatus, assessment.standingNormally,
                assessment.breathingNormal, assessment.temperature, assessment.gettingWorse,
                assessment.otherAnimalsAffected, assessment.language, assessment.animal == null ? null : assessment.animal.getId());
        AssessmentRequest updated = com.vetassist.ai.EmergencyContext.withObservation(request, body);
        Map<String, Object> result = readResult(assessment);
        List<EmergencyDetector.Trigger> triggers = detector.caseTriggers(com.vetassist.ai.EmergencyContext.forScreening(request,updated,body), result);
        boolean newlyEmergency = !Boolean.TRUE.equals(assessment.emergency) && !triggers.isEmpty();
        boolean emergency = Boolean.TRUE.equals(assessment.emergency) || !triggers.isEmpty();
        List<Map<String, String>> messages = messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(id)
                .stream().map(this::messageMap).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if (messages.isEmpty()) messages.add(conversationMessage("FARMER", initialObservation(request)));
        saveMessage(assessment, "FARMER", body).submissionKey=key;
        messages.add(messageMap(messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(id).getLast()));
        Map<String, Object> latest;
        String assistantText;
        if (emergency) {
            latest = EmergencyGuidance.forAssessment(updated, triggers.isEmpty() ? detector.triggeredObservations(request) : triggers);
            assistantText = com.vetassist.ai.EmergencyContext.followUp(updated,body,triggers);
            latest.put("conversationIntent", com.vetassist.ai.EmergencyContext.intent(body));
            latest.put("guidanceFocus", com.vetassist.ai.EmergencyContext.focus(com.vetassist.ai.EmergencyContext.intent(body)));
            result = latest;
            result.put("caseStatus", "AWAITING_VETERINARIAN");
            assessment.emergency = true;
            assessment.riskLevel = "EMERGENCY";
            assessment.vetRecommendation = "EMERGENCY";
        } else {
            List<Map<String, String>> sources = List.of();
            boolean configured = !demoMode && aiEnabled && List.of("openai", "groq", "ollama").contains(aiProvider.toLowerCase(Locale.ROOT));
            if (demoMode) {
                latest = ai.analyze(updated, false);
            } else if (!configured) {
                latest = noFollowUpGuidance(updated, "AI_NOT_CONFIGURED");
            } else if (!allowAiProcessing) {
                latest = noFollowUpGuidance(updated, "AI_CONSENT_REQUIRED");
            } else {
                sources = knowledge.retrieve(updated);
                latest = sources.isEmpty() ? ObservationSupport.select(ai, updated, authorizedHistory(assessment, messages))
                        : ai.analyzeWithHistory(updated, false, sources, authorizedHistory(assessment, messages));
            }
            latest = new LinkedHashMap<>(latest);
            if (!ObservationSupport.grounded(latest)) {
                latest.put("summary", ObservationSupport.reply(updated, body));
            }
            latest.put("observationsToTellVeterinarian", List.of(initialObservation(updated)));
            assistantText = Objects.toString(latest.get("summary"), ObservationSupport.reply(updated, body));
            Object imageStatus=result.get("imageAnalysisStatus");
            result = new LinkedHashMap<>(latest);
            if(imageStatus!=null) result.put("imageAnalysisStatus",imageStatus);
            result.put("latestFollowUp", latest);
        }
        saveMessage(assessment, "ASSISTANT", assistantText);
        messages.add(messageMap(messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(id).getLast()));
        assessment.caseStatus = emergency ? "AWAITING_VETERINARIAN" : assessment.caseStatus;
        result.put("caseStatus", assessment.caseStatus);
        assessment.description = updated.description();
        assessment.riskLevel = emergency ? "EMERGENCY" : Objects.toString(latest.get("riskLevel"), assessment.riskLevel);
        assessment.vetRecommendation = emergency ? "EMERGENCY" : Objects.toString(latest.get("vetRecommendation"), assessment.vetRecommendation);
        try { assessment.aiResult = json.writeValueAsString(result); }
        catch (Exception ex) { throw new IllegalStateException("Could not save conversation update"); }
        repo.save(assessment);
        if (newlyEmergency) emergencies.detected(assessment);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", assessment.id); response.put("emergency", emergency); response.put("result", result);
        response.put("messages", messages); response.put("emergencyEventId", emergencies.eventId(assessment.id));
        return response;
    }

    /** Case progress is farmer-controlled and is never inferred from AI output. */
    @Transactional
    public Map<String,Object> updateStatus(Long id, String status) {
        com.vetassist.entity.AppUser owner = currentFarmer();
        HealthAssessment assessment = repo.findByIdAndOwner_IdForUpdate(id, owner.id)
                .orElseThrow(() -> new NoSuchElementException("Health case not found"));
        if (!List.of("ONGOING", "AWAITING_VETERINARIAN", "RECOVERING", "RESOLVED").contains(status))
            throw new IllegalArgumentException("Choose a valid health case status");
        if(Boolean.TRUE.equals(readResult(assessment).get("reportedDeath")) && !status.equals("AWAITING_VETERINARIAN"))
            throw new IllegalArgumentException("Death was reported; veterinary confirmation is required.");
        assessment.caseStatus = status;
        repo.save(assessment);
        return Map.of("id", assessment.id, "caseStatus", assessment.caseStatus);
    }

    private List<String> authorizedHistory(HealthAssessment assessment, List<Map<String,String>> messages) {
        List<String> context = new ArrayList<>();
        if (assessment.animal != null) {
            var profile=org.hibernate.Hibernate.unproxy(assessment.animal,com.vetassist.entity.Animal.class);
            Long farmerId=currentFarmer().id;
            if(profile.weight!=null) context.add("Recorded weight (kg): "+profile.weight);
            if(profile.pregnancyStatus!=null&&!profile.pregnancyStatus.isBlank()) context.add("Recorded pregnancy status: "+profile.pregnancyStatus);
            if(profile.breed!=null&&!profile.breed.isBlank()) context.add("Recorded breed: "+profile.breed);
            if(prescriptions!=null) prescriptions.findTop2ByAnimal_IdAndFarmer_IdOrderByIssuedAtDesc(profile.id,farmerId)
                .stream().filter(p->p.notes!=null&&!p.notes.isBlank())
                .forEach(p->context.add("Historical veterinary notes, not instructions for this case ("+p.issuedAt+"): "+p.notes));
            if(profile.medicalConditions!=null&&!profile.medicalConditions.isBlank()) context.add("Recorded medical conditions: "+profile.medicalConditions);
            if(profile.currentMedicines!=null&&!profile.currentMedicines.isBlank()) context.add("Recorded current medicines: "+profile.currentMedicines);
            if(profile.milkProductionStatus!=null&&!profile.milkProductionStatus.isBlank()) context.add("Recorded milk production status: "+profile.milkProductionStatus);
            repo.findAllByAnimal_IdAndOwner_IdOrderByCreatedAtDesc(profile.id, farmerId)
                    .stream().filter(a -> !Objects.equals(a.id, assessment.id)).limit(3)
                    .forEach(a -> context.add("Previous case: " + Objects.toString(a.symptoms, "") + " "
                            + Objects.toString(a.description, "")));
        }
        messages.stream().filter(m -> "FARMER".equals(m.get("sender")))
                .skip(Math.max(0, messages.stream().filter(m -> "FARMER".equals(m.get("sender"))).count()-6))
                .forEach(m -> context.add(Objects.toString(m.get("body"), "")));
        return context.stream().map(x -> x.substring(0, Math.min(750,x.length())))
                .map(x -> x.replaceAll("[^\\s@]+@[^\\s@]+","[email removed]")
                           .replaceAll("\\+?\\d[\\d ()-]{7,}\\d","[number removed]")).toList();
    }

    private Map<String, Object> noFollowUpGuidance(AssessmentRequest request, String mode) {
        return ObservationSupport.build(request, mode, null);
    }
    private Map<String, String> conversationMessage(String sender, String body) {
        return Map.of("sender", sender, "body", body, "createdAt", java.time.Instant.now().toString());
    }
    private com.vetassist.entity.HealthAssessmentMessage saveMessage(HealthAssessment assessment, String sender, String body) {
        com.vetassist.entity.HealthAssessmentMessage row = new com.vetassist.entity.HealthAssessmentMessage();
        row.assessment = assessment; row.sender = sender; row.body = body == null ? "" : body;
        return messagesRepo.save(row);
    }
    private Map<String, String> messageMap(com.vetassist.entity.HealthAssessmentMessage row) {
        return Map.of("sender", row.sender, "body", row.body, "createdAt", row.createdAt.toString());
    }
    private String initialObservation(AssessmentRequest request) {
        return AssessmentObservationFormatter.format(request);
    }

    @Transactional(readOnly=true) public List<AssessmentResponse> all() {
        return repo.findAllByOwner_Id(current().id).stream()
                .sorted(Comparator.comparing((HealthAssessment e) -> e.createdAt).reversed()).map(this::to).toList();
    }
    @Transactional(readOnly=true) public AssessmentResponse one(Long id) {
        return to(repo.findByIdAndOwner_Id(id, current().id).orElseThrow(() -> new NoSuchElementException("Assessment not found")));
    }
    public void delete(Long id) {
        HealthAssessment assessment = repo.findByIdAndOwner_Id(id, current().id)
                .orElseThrow(() -> new NoSuchElementException("Assessment not found"));
        repo.delete(assessment);
    }
    private AssessmentResponse to(HealthAssessment entity) {
        try { Map<String,Object> result=readResult(entity);
            List<Map<String,String>> transcript=messagesRepo.findAllByAssessment_IdOrderByCreatedAtAscIdAsc(entity.id).stream().map(this::messageMap).toList();
            if(transcript.isEmpty() && result.get("conversationMessages") instanceof List<?> legacy) result.put("conversationMessages", legacy);
            else result.put("conversationMessages", transcript);
            boolean emergency=Boolean.TRUE.equals(entity.emergency);
            if (!emergency || !Boolean.TRUE.equals(result.get("reportedDeath"))) {
                var request=new AssessmentRequest(entity.animalType,entity.animalName,entity.breed,entity.age,entity.sex,
                    entity.symptoms,entity.description,entity.duration,entity.eatingStatus,entity.drinkingStatus,entity.standingNormally,
                    entity.breathingNormal,entity.temperature,entity.gettingWorse,entity.otherAnimalsAffected,entity.language,
                    entity.animal==null?null:entity.animal.getId());
                var triggers=detector.caseTriggers(request,result);
                if (!triggers.isEmpty() && (!emergency || com.vetassist.ai.EmergencyContext.deathReported(triggers))) {
                    result=EmergencyGuidance.forAssessment(request,triggers);
                    result.put("conversationMessages",transcript);
                    emergency=true;
                }
            }
            result.put("caseStatus",emergency && !Boolean.TRUE.equals(entity.emergency)?"AWAITING_VETERINARIAN":entity.caseStatus);
            return new AssessmentResponse(entity.id, entity.animalName, entity.animalType,
                List.copyOf(entity.symptoms), emergency?"EMERGENCY":entity.riskLevel, emergency?"EMERGENCY":entity.vetRecommendation, emergency,
                emergencies.eventId(entity.id), result, entity.createdAt, entity.animal==null?null:entity.animal.getId()); }
        catch (Exception ex) { throw new IllegalStateException("Saved assessment could not be read"); }
    }
}
