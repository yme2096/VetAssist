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
    private final AIService ai;
    private final EmergencyDetector detector;
    private final ObjectMapper json;
    private final com.vetassist.repository.AppUserRepository users;
    private final KnowledgeRetrievalService knowledge;
    private final EmergencyEscalationService emergencies;
    private final com.vetassist.repository.AnimalRepository animals;
    private boolean demoMode = true;
    private boolean aiEnabled;
    private String aiProvider = "openai";

    public AssessmentService(HealthAssessmentRepository repo, AIService ai, EmergencyDetector detector,
            ObjectMapper json, com.vetassist.repository.AppUserRepository users,
            KnowledgeRetrievalService knowledge, EmergencyEscalationService emergencies,
            com.vetassist.repository.AnimalRepository animals) {
        this.repo = repo; this.ai = ai; this.detector = detector; this.json = json; this.users = users;
        this.knowledge = knowledge; this.emergencies = emergencies; this.animals = animals;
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

    @Transactional public AssessmentResponse create(AssessmentRequest request) { return create(request, null, null); }

    @Transactional public AssessmentResponse create(AssessmentRequest request, byte[] image, String imageType) {
        List<EmergencyDetector.Trigger> triggers = detector.triggeredObservations(request);
        boolean emergency = !triggers.isEmpty();
        // This branch is deliberately synchronous, deterministic and independent of AI, retrieval and I/O.
        Map<String, Object> result = emergency ? EmergencyGuidance.forAssessment(request, triggers)
                : ai.analyze(request, false, knowledge.retrieve(request), imageType, image);
        if (emergency && image != null) result.put("imageAnalysisStatus", "NOT_ANALYZED_EMERGENCY_BYPASS");
        HealthAssessment assessment = new HealthAssessment();
        assessment.owner = current();
        if (request.animalId() != null) assessment.animal = animals
                .findByIdAndOwner_Id(request.animalId(), assessment.owner.id)
                .orElseThrow(() -> new NoSuchElementException("Animal not found"));
        assessment.animalName = request.animalName(); assessment.animalType = request.animalType();
        assessment.breed = request.breed(); assessment.age = request.age(); assessment.sex = request.sex();
        assessment.symptoms = request.symptoms() == null ? List.of() : request.symptoms();
        assessment.description = request.description(); assessment.duration = request.duration();
        assessment.eatingStatus = request.eatingStatus(); assessment.drinkingStatus = request.drinkingStatus();
        assessment.standingNormally = request.standingNormally(); assessment.breathingNormal = request.breathingNormal();
        assessment.temperature = request.temperature(); assessment.gettingWorse = request.gettingWorse();
        assessment.otherAnimalsAffected = request.otherAnimalsAffected();
        assessment.language = "te".equalsIgnoreCase(request.language()) ? "te" : "en";
        assessment.imageData = image; assessment.imageContentType = imageType; assessment.emergency = emergency;
        assessment.riskLevel = (String) result.get("riskLevel");
        assessment.vetRecommendation = (String) result.get("vetRecommendation");
        try { assessment.aiResult = json.writeValueAsString(result); }
        catch (Exception ex) { throw new IllegalStateException("Could not prepare safe guidance"); }
        HealthAssessment saved = repo.save(assessment);
        if (emergency) emergencies.detected(saved);
        return to(saved);
    }

    /** Called only after the emergency page has rendered its immediate deterministic warning. */
    @Transactional
    public Map<String, Object> emergencyExplanation(Long id) {
        HealthAssessment assessment = repo.findByIdAndOwner_Id(id, current().id)
                .orElseThrow(() -> new NoSuchElementException("Assessment not found"));
        if (!Boolean.TRUE.equals(assessment.emergency))
            throw new IllegalArgumentException("Additional emergency guidance is available only for emergency assessments");
        AssessmentRequest request = new AssessmentRequest(assessment.animalType, assessment.animalName,
                assessment.breed, assessment.age, assessment.sex, assessment.symptoms, assessment.description,
                assessment.duration, assessment.eatingStatus, assessment.drinkingStatus, assessment.standingNormally,
                assessment.breathingNormal, assessment.temperature, assessment.gettingWorse,
                assessment.otherAnimalsAffected, assessment.language,
                assessment.animal == null ? null : assessment.animal.id);

        List<Map<String, String>> sources = knowledge.retrieve(request);
        Map<String, Object> reviewedPrecautions = knowledge.retrieveEmergencyPrecautions(request);
        Map<String, Object> response = new LinkedHashMap<>();
        boolean configured = !demoMode && aiEnabled && List.of("openai", "ollama", "groq").contains(aiProvider.toLowerCase(Locale.ROOT));
        response.put("serviceMode", !configured ? "AI_NOT_CONFIGURED"
                : sources.isEmpty() ? "RAG_SOURCES_UNAVAILABLE" : "AI_PROVIDER_UNAVAILABLE");
        response.put("riskLevel", "EMERGENCY");
        response.put("vetRecommendation", "EMERGENCY");
        response.put("dataSources", sources.stream().map(s -> Map.of("title", s.get("title"),
                "sourceUrl", Objects.toString(s.get("sourceUrl"), ""))).toList());
        response.put("preventivePrecautions", reviewedPrecautions.get("precautions"));
        response.put("precautionSources", reviewedPrecautions.get("sources"));
        if (configured && !sources.isEmpty()) {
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
        try {
            Map<String, Object> saved = json.readValue(assessment.aiResult, new TypeReference<>() {});
            saved.put("additionalGuidance", response);
            assessment.aiResult = json.writeValueAsString(saved);
            repo.save(assessment);
        } catch (Exception ex) { throw new IllegalStateException("Could not save additional guidance"); }
        return response;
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
        try { return new AssessmentResponse(entity.id, entity.animalName, entity.animalType,
                List.copyOf(entity.symptoms), entity.riskLevel, entity.vetRecommendation, entity.emergency,
                emergencies.eventId(entity.id), json.readValue(entity.aiResult, new TypeReference<>() {}), entity.createdAt); }
        catch (Exception ex) { throw new IllegalStateException("Saved assessment could not be read"); }
    }
}
