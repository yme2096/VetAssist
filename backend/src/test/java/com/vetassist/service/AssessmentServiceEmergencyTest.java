package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.ai.AIService;
import com.vetassist.dto.AssessmentRequest;
import com.vetassist.entity.AppUser;
import com.vetassist.entity.HealthAssessment;
import com.vetassist.entity.UserRole;
import com.vetassist.repository.AnimalRepository;
import com.vetassist.repository.AppUserRepository;
import com.vetassist.repository.HealthAssessmentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.anyBoolean;

class AssessmentServiceEmergencyTest {
    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void emergencyAssessmentBypassesKnowledgeAndAiAndEscalatesImmediately() {
        HealthAssessmentRepository assessments = mock(HealthAssessmentRepository.class);
        AIService ai = mock(AIService.class);
        AppUserRepository users = mock(AppUserRepository.class);
        KnowledgeRetrievalService knowledge = mock(KnowledgeRetrievalService.class);
        EmergencyEscalationService emergencies = mock(EmergencyEscalationService.class);
        AnimalRepository animals = mock(AnimalRepository.class);
        var messages = mock(com.vetassist.repository.HealthAssessmentMessageRepository.class);
        AppUser farmer = new AppUser();
        farmer.email = "farmer@example.test";
        farmer.role = UserRole.FARMER;
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(farmer.email, "test"));
        when(users.findByEmail(farmer.email)).thenReturn(Optional.of(farmer));
        when(assessments.save(any(HealthAssessment.class))).thenAnswer(call -> call.getArgument(0));

        AssessmentService service = new AssessmentService(assessments, ai, new EmergencyDetector(), new ObjectMapper(),
                users, knowledge, emergencies, animals, messages);
        AssessmentRequest request = new AssessmentRequest("Cow", "Lakshmi", null, null, null,
                List.of("Difficulty breathing"), "", "LESS_THAN_6_HOURS", "NORMAL", "NORMAL",
                true, false, null, false, false, "en");

        var result = service.create(request, new byte[]{1, 2, 3}, "image/jpeg");

        assertTrue(result.emergency());
        assertEquals("EMERGENCY", result.riskLevel());
        assertEquals("EMERGENCY_RULES", result.result().get("serviceMode"));
        assertEquals("NOT_ANALYZED_EMERGENCY_BYPASS", result.result().get("imageAnalysisStatus"));
        assertTrue(((String) result.result().get("summary")).contains("Breathing difficulty or abnormal breathing"));
        assertEquals(List.of("Breathing difficulty or abnormal breathing"), result.result().get("triggeredObservations"));
        verifyNoInteractions(ai, knowledge);
        verify(emergencies).detected(any(HealthAssessment.class));
        verify(emergencies).eventId(null);
    }

    @Test
    void optionalExplanationRunsOnlyAfterEmergencyAndCannotLowerPersistedRisk() {
        HealthAssessmentRepository assessments = mock(HealthAssessmentRepository.class);
        AIService ai = mock(AIService.class);
        AppUserRepository users = mock(AppUserRepository.class);
        KnowledgeRetrievalService knowledge = mock(KnowledgeRetrievalService.class);
        EmergencyEscalationService emergencies = mock(EmergencyEscalationService.class);
        AnimalRepository animals = mock(AnimalRepository.class);
        var messages = mock(com.vetassist.repository.HealthAssessmentMessageRepository.class);
        AppUser farmer = new AppUser(); farmer.id=7L; farmer.email="owner@example.test"; farmer.role=UserRole.FARMER;
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(farmer.email,"test"));
        when(users.findByEmail(farmer.email)).thenReturn(Optional.of(farmer));
        HealthAssessment entity = new HealthAssessment(); entity.id=9L; entity.owner=farmer; entity.emergency=true;
        entity.animalType="Cow"; entity.language="en"; entity.symptoms=List.of("Difficulty breathing");
        entity.duration="LESS_THAN_6_HOURS"; entity.aiResult="{\"serviceMode\":\"EMERGENCY_RULES\",\"riskLevel\":\"EMERGENCY\"}";
        when(assessments.findByIdAndOwner_Id(9L,farmer.id)).thenReturn(Optional.of(entity));

        when(knowledge.retrieveEmergencyPrecautions(any(AssessmentRequest.class))).thenReturn(Map.of("precautions",List.of(),"sources",List.of()));
        when(ai.analyze(any(AssessmentRequest.class),org.mockito.ArgumentMatchers.eq(true),any(),any(),any()))
                .thenReturn(Map.of("serviceMode","GROQ_RAG","summary","Additional reviewed explanation","followUpQuestions",List.of(),"riskLevel","LOW","vetRecommendation","NONE"));
        when(assessments.save(any(HealthAssessment.class))).thenAnswer(call -> call.getArgument(0));

        AssessmentService service=new AssessmentService(assessments,ai,new EmergencyDetector(),new ObjectMapper(),users,knowledge,emergencies,animals,messages);
        var clinical=mock(ClinicalReviewService.class);
        when(clinical.precautions(any(),any(),any())).thenReturn(Map.of("recommendations",List.of(Map.of(
            "title","Synthetic","instructions","Test","contraindications","Test limit","restrictions","Test restriction",
            "sources",List.of("https://example.test/guidance"))),"precautions",List.of("Test"),"sources",List.of()));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"clinical",clinical);
        service.setDemoMode(false); service.setAiEnabled(true); service.setAiProvider("groq");
        Map<String,Object> response=service.emergencyExplanation(9L, true);

        assertEquals("GROQ_RAG",response.get("serviceMode"));
        assertEquals("EMERGENCY",response.get("riskLevel"));
        assertEquals("EMERGENCY",response.get("vetRecommendation"));
        verify(assessments,never()).save(any());
        assertTrue(!entity.aiResult.contains("additionalGuidance"));
    }

    @Test
    void lackOfConsentSkipsRemoteRetrievalAndSuppressesLegacyCachedPrecautions() {
        var assessments=mock(HealthAssessmentRepository.class);
        var ai=mock(AIService.class);
        var users=mock(AppUserRepository.class);
        var knowledge=mock(KnowledgeRetrievalService.class);
        AppUser farmer=new AppUser(); farmer.id=7L; farmer.email="owner@example.test"; farmer.role=UserRole.FARMER;
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(farmer.email,"test"));
        when(users.findByEmail(farmer.email)).thenReturn(Optional.of(farmer));
        HealthAssessment entity=new HealthAssessment(); entity.id=9L; entity.owner=farmer; entity.emergency=true;
        entity.animalType="Cow"; entity.language="en"; entity.description="Swollen abdomen";
        entity.aiResult="{\"serviceMode\":\"EMERGENCY_RULES\",\"additionalGuidance\":{\"preventivePrecautions\":[\"obsolete\"]}}";
        when(assessments.findByIdAndOwner_Id(9L,farmer.id)).thenReturn(Optional.of(entity));

        var service=new AssessmentService(assessments,ai,new EmergencyDetector(),new ObjectMapper(),users,knowledge,
                mock(EmergencyEscalationService.class),mock(AnimalRepository.class),
                mock(com.vetassist.repository.HealthAssessmentMessageRepository.class));
        service.setDemoMode(false); service.setAiEnabled(true); service.setAiProvider("groq");
        var clinical=mock(ClinicalReviewService.class);
        when(clinical.precautions(any(),any(),any())).thenReturn(Map.of("recommendations",List.of(),"precautions",List.of(),"sources",List.of()));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"clinical",clinical);
        var result=service.emergencyExplanation(9L, false);
        assertEquals("AI_CONSENT_REQUIRED",result.get("serviceMode"));
        assertEquals(List.of(),result.get("preventivePrecautions"));
        assertTrue(!service.one(9L).result().containsKey("additionalGuidance"));
        verify(knowledge,never()).retrieve(any());
        verifyNoInteractions(ai);
    }

    @Test
    void demoModeDoesNotUseDemoAdapterAsLiveEmergencyExplanation() {
        HealthAssessmentRepository assessments = mock(HealthAssessmentRepository.class);
        AIService ai = mock(AIService.class);
        AppUserRepository users = mock(AppUserRepository.class);
        KnowledgeRetrievalService knowledge = mock(KnowledgeRetrievalService.class);
        EmergencyEscalationService emergencies = mock(EmergencyEscalationService.class);
        AnimalRepository animals = mock(AnimalRepository.class);
        var messages = mock(com.vetassist.repository.HealthAssessmentMessageRepository.class);
        AppUser farmer = new AppUser(); farmer.id=7L; farmer.email="owner@example.test";
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(farmer.email,"test"));
        when(users.findByEmail(farmer.email)).thenReturn(Optional.of(farmer));
        HealthAssessment entity = new HealthAssessment(); entity.id=9L; entity.owner=farmer; entity.emergency=true;
        entity.animalType="Cow"; entity.language="en"; entity.symptoms=List.of("Difficulty breathing");
        entity.aiResult="{\"serviceMode\":\"EMERGENCY_RULES\",\"riskLevel\":\"EMERGENCY\"}";
        when(assessments.findByIdAndOwner_Id(9L,farmer.id)).thenReturn(Optional.of(entity));
        when(knowledge.retrieve(any(AssessmentRequest.class))).thenReturn(List.of(Map.of("title","Approved","sourceUrl","","excerpt","text")));
        when(knowledge.retrieveEmergencyPrecautions(any(AssessmentRequest.class))).thenReturn(Map.of("precautions",List.of(),"sources",List.of()));
        when(assessments.save(any(HealthAssessment.class))).thenAnswer(call -> call.getArgument(0));

        AssessmentService service=new AssessmentService(assessments,ai,new EmergencyDetector(),new ObjectMapper(),users,knowledge,emergencies,animals,messages);
        Map<String,Object> response=service.emergencyExplanation(9L, true);
        assertEquals("AI_NOT_CONFIGURED",response.get("serviceMode"));
        assertEquals("EMERGENCY",response.get("riskLevel"));
        verify(ai,never()).analyze(any(),anyBoolean(),any(),any(),any());
    }
}
