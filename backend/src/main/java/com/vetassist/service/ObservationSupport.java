package com.vetassist.service;

import com.vetassist.ai.AIService;
import com.vetassist.ai.ObservationQuestions;
import com.vetassist.dto.AssessmentRequest;
import java.util.*;

/** Non-clinical report summaries and questions remain available without reviewed treatment sources. */
final class ObservationSupport {
    private ObservationSupport() {}
    static Map<String,Object> build(AssessmentRequest r, String mode, Map<String,Object> selection) {
        boolean te = "te".equalsIgnoreCase(r.language());
        Set<String> allowed = ObservationQuestions.available(r);
        List<?> selected = selection != null && selection.get("questionIds") instanceof List<?> ids ? ids : List.of();
        List<String> questions = selected.stream().filter(String.class::isInstance).map(String.class::cast)
                .filter(allowed::contains).distinct().limit(2).map(id -> ObservationQuestions.text(id, te)).toList();
        if (questions.isEmpty()) questions = allowed.stream().limit(2).map(id -> ObservationQuestions.text(id, te)).toList();
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("serviceMode", mode); result.put("language", te ? "te" : "en");
        result.put("riskLevel", Boolean.TRUE.equals(r.gettingWorse()) ? "HIGH" : "MODERATE");
        result.put("vetRecommendation", Boolean.TRUE.equals(r.gettingWorse()) ? "URGENT" : "RECOMMENDED");
        result.put("summary", (te ? "మీరు తెలిపిన వివరాలు: " : "Reported observations: ") + AssessmentObservationFormatter.format(r));
        result.put("followUpQuestions", questions);
        result.put("dataSources", List.of());
        result.put("reviewedSourcesAvailable", false);
        result.put("disclaimer", te ? "ఇది నిర్ధారణ లేదా చికిత్స కాదు. పశువైద్యుడిని సంప్రదించండి."
                : "This is a report of observations, not a diagnosis or treatment. Consult a veterinarian.");
        return result;
    }
    static Map<String,Object> select(AIService ai, AssessmentRequest r, List<String> history) {
        Map<String,Object> selection = ai.selectObservationQuestions(r, history);
        String mode = Objects.toString(selection.get("serviceMode"), "AI_PROVIDER_UNAVAILABLE");
        return build(r, mode, selection);
    }
}