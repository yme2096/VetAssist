package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SafeDemoAIServiceTest {
    @Test void demoPersonalizesReportedEnglishSignsWithoutPretendingToBeAI() {
        var request = new AssessmentRequest("Cow", "Lakshmi", null, null, null,
                List.of("Cough", "Loss of appetite"), "not drinking today", "ONE_TO_3_DAYS",
                "LOW", "LOW", true, true, null, false, false, "en");
        var result = new SafeDemoAIService().analyze(request, false);
        assertEquals("DEMO_RULE_BASED", result.get("serviceMode"));
        assertTrue(result.get("summary").toString().contains("Cough"));
        assertTrue(((List<?>)result.get("followUpQuestions")).stream().anyMatch(q -> q.toString().contains("last eat or drink")));
        assertFalse(result.containsKey("possibleConcerns"));
        assertFalse(result.containsKey("preventivePrecautions"));
    }

    @Test void demoPersonalizesReportedTeluguSignsWithoutDiagnosisOrMedicine() {
        var request = new AssessmentRequest("Cow", "Lakshmi", null, null, null,
                List.of("Cough"), "", "ONE_TO_3_DAYS", "NORMAL", "NORMAL",
                true, true, null, false, false, "te");
        var result = new SafeDemoAIService().analyze(request, false);
        assertTrue(result.get("summary").toString().contains("దగ్గు"));
        assertFalse(result.get("summary").toString().toLowerCase().contains("diagnosis"));
        assertFalse(result.containsKey("possibleConcerns"));
        assertFalse(result.toString().toLowerCase().matches(".*\\b\\d+\\s*(mg|ml|dose).*"));
    }
}
