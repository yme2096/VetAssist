package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.*;

public interface AIService {
    Map<String,Object> analyze(AssessmentRequest request, boolean emergency);
    default Map<String,Object> analyzeWithHistory(AssessmentRequest request, boolean emergency,
            List<Map<String,String>> sources, List<String> history) {
        return analyze(request, emergency, sources, null, null);
    }
    default Map<String,Object> analyze(AssessmentRequest request, boolean emergency,
            List<Map<String,String>> sources, String imageType, byte[] imageData) {
        return analyze(request, emergency);
    }
    default Map<String,Object> selectObservationQuestions(AssessmentRequest request, List<String> history) {
        return Map.of("serviceMode", "AI_NOT_CONFIGURED");
    }
}