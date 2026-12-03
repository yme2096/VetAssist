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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
        AppUser farmer = new AppUser();
        farmer.email = "farmer@example.test";
        farmer.role = UserRole.FARMER;
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(farmer.email, "test"));
        when(users.findByEmail(farmer.email)).thenReturn(Optional.of(farmer));
        when(assessments.save(any(HealthAssessment.class))).thenAnswer(call -> call.getArgument(0));

        AssessmentService service = new AssessmentService(assessments, ai, new EmergencyDetector(), new ObjectMapper(),
                users, knowledge, emergencies, animals);
        AssessmentRequest request = new AssessmentRequest("Cow", "Lakshmi", null, null, null,
                List.of("Difficulty breathing"), "", "LESS_THAN_6_HOURS", "NORMAL", "NORMAL",
                true, false, null, false, false, "en");

        var result = service.create(request, new byte[]{1, 2, 3}, "image/jpeg");

        assertTrue(result.emergency());
        assertEquals("EMERGENCY", result.riskLevel());
        assertEquals("EMERGENCY_RULES", result.result().get("serviceMode"));
        assertEquals("NOT_ANALYZED_EMERGENCY_BYPASS", result.result().get("imageAnalysisStatus"));
        assertTrue(((String) result.result().get("summary")).contains("do not wait for an AI response"));
        verifyNoInteractions(ai, knowledge);
        verify(emergencies).detected(any(HealthAssessment.class));
        verify(emergencies).eventId(null);
    }
}
