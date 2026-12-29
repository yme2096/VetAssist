package com.vetassist.service;

import com.vetassist.ai.*;
import com.vetassist.dto.AssessmentRequest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Optional, consented selection of fixed non-clinical questions. Never supplies treatment. */
final class EmergencyConversationQuestions {
    private static final ConcurrentHashMap<String,Long> LAST_REQUEST=new ConcurrentHashMap<>();
    private EmergencyConversationQuestions() {}
    static Map<String,Object> select(String scope, AssessmentRequest request, List<EmergencyDetector.Trigger> triggers,
            List<String> history, AIService ai, boolean configured, boolean consent) {
        if(!consent) return Map.of("serviceMode","AI_CONSENT_REQUIRED");
        if(!configured) return Map.of("serviceMode","AI_NOT_CONFIGURED");
        long now=System.currentTimeMillis();
        if(LAST_REQUEST.size()>5000) LAST_REQUEST.entrySet().removeIf(e->now-e.getValue()>60000);
        if(LAST_REQUEST.size()>5000) return Map.of("serviceMode","AI_RATE_LIMITED");
        Long previous=LAST_REQUEST.putIfAbsent(scope,now);
        if(previous!=null && now-previous<15000) return Map.of("serviceMode","AI_RATE_LIMITED");
        if(previous!=null && !LAST_REQUEST.replace(scope,previous,now)) return Map.of("serviceMode","AI_RATE_LIMITED");
        Set<String> unanswered=EmergencyContext.unanswered(request,triggers);
        if(unanswered.isEmpty()) return Map.of("serviceMode","NO_UNANSWERED_QUESTIONS","questions",List.of());
        try {
            Map<String,Object> selected=ai.selectObservationQuestions(request,history);
            String mode=Objects.toString(selected.get("serviceMode"),"AI_PROVIDER_UNAVAILABLE");
            if(!Set.of("GROQ_OBSERVATIONS","OPENAI_OBSERVATIONS","OLLAMA_OBSERVATIONS").contains(mode))
                return Map.of("serviceMode",mode.equals("AI_NOT_CONFIGURED")?mode:"AI_PROVIDER_UNAVAILABLE");
            List<?> ids=selected.get("questionIds") instanceof List<?> list?list:List.of();
            boolean te="te".equalsIgnoreCase(request.language());
            List<String> questions=ids.stream().filter(String.class::isInstance).map(String.class::cast)
                .filter(unanswered::contains).distinct().limit(2).map(id->ObservationQuestions.text(id,te)).toList();
            if(questions.isEmpty()) return Map.of("serviceMode","NO_UNANSWERED_QUESTIONS","questions",List.of());
            return Map.of("serviceMode",mode,"questions",questions);
        } catch(RuntimeException ex) {
            return Map.of("serviceMode","AI_PROVIDER_UNAVAILABLE");
        }
    }
    static boolean configured(boolean demo,boolean enabled,String provider) {
        return !demo && enabled && Set.of("groq","openai","ollama").contains(Objects.toString(provider,"").toLowerCase(Locale.ROOT));
    }
}
