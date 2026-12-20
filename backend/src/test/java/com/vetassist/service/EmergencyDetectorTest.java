package com.vetassist.service;

import com.vetassist.ai.EmergencyGuidance;
import com.vetassist.dto.AssessmentRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyDetectorTest {
    private final EmergencyDetector detector = new EmergencyDetector();

    private AssessmentRequest request(String language, List<String> symptoms, String description,
                                      Boolean standing, Boolean breathing) {
        return new AssessmentRequest("Cow", "Lakshmi", null, null, null, symptoms, description,
                "LESS_THAN_6_HOURS", "NORMAL", "NORMAL", standing, breathing, null, false, false, language);
    }

    @Test void detectsAndExplainsEnglishBreathingObservation() {
        var request = request("en", List.of("Difficulty breathing"), "", true, true);
        var triggers = detector.triggeredObservations(request);
        assertEquals("BREATHING", triggers.getFirst().key());
        assertTrue(EmergencyGuidance.forAssessment(request, triggers).get("summary").toString()
                .contains("Breathing difficulty or abnormal breathing"));
    }

    @Test void detectsAndExplainsTeluguBreathingObservation() {
        var request = request("te", List.of(), "శ్వాస తీసుకోవడం కష్టం", true, true);
        var triggers = detector.triggeredObservations(request);
        assertTrue(detector.isEmergency(request));
        var guidance = EmergencyGuidance.forAssessment(request, triggers);
        assertTrue(guidance.get("summary").toString().contains("శ్వాసలో ఇబ్బంది"));
        assertEquals("EMERGENCY", guidance.get("riskLevel"));
    }

    @Test void abnormalBreathingFlagTriggersAndNormalCoughDoesNot() {
        assertTrue(detector.isEmergency(request("en", List.of("Cough"), "", true, false)));
        assertFalse(detector.isEmergency(request("en", List.of("Cough"), "", true, true)));
    }

    @Test void bilingualBloatAndDistressSurviveLongCaseUpdates() {
        for (String language : List.of("en", "te")) {
            boolean te = "te".equals(language);
            var first = request(language,List.of(),te?"ఆవు కడుపు బాగా ఉబ్బింది":"Her left flank is swollen",null,null);
            var triggers = detector.triggeredObservations(first);
            assertEquals(List.of("BLOAT"),triggers.stream().map(EmergencyDetector.Trigger::key).toList());
            var prior = EmergencyGuidance.forAssessment(first, triggers);
            assertTrue(prior.get("followUpQuestions").toString().contains(te?"వాపు":"swelling"));
            var followup = request(language,List.of(),te?"శ్వాస తీసుకోవడంలో ఇబ్బంది":"She’s struggling to breathe",null,null);
            assertEquals(List.of("BREATHING","BLOAT"),detector.caseTriggers(followup,prior).stream()
                    .map(EmergencyDetector.Trigger::key).toList());
        }
    }

    @Test void relevantEmergencyFollowUpDoesNotReplaceImmediateContact() {
        var request = request("en", List.of("Possible poison exposure"), "", true, true);
        var guidance = EmergencyGuidance.forAssessment(request, detector.triggeredObservations(request));
        assertTrue(((List<?>)guidance.get("followUpQuestions")).getFirst().toString().contains("substance"));
        assertTrue(((List<?>)guidance.get("followUpQuestions")).getLast().toString().contains("Do not delay"));
        assertFalse(guidance.containsKey("possibleConcerns"));
    }
}
