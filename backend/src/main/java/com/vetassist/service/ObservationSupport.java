package com.vetassist.service;

import com.vetassist.ai.AIService;
import com.vetassist.ai.ObservationQuestions;
import com.vetassist.ai.EmergencyContext;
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
        if (questions.isEmpty()) questions = java.util.stream.Stream.concat(
                List.of("onset","drinking","standing","breathing","change").stream(), allowed.stream())
                .filter(allowed::contains).distinct().limit(2).map(id -> ObservationQuestions.text(id, te)).toList();
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("serviceMode", mode); result.put("language", te ? "te" : "en");
        result.put("riskLevel", Boolean.TRUE.equals(r.gettingWorse()) ? "HIGH" : "MODERATE");
        result.put("vetRecommendation", Boolean.TRUE.equals(r.gettingWorse()) ? "URGENT" : "RECOMMENDED");
        result.put("summary", reply(r, r.description()));
        result.put("observationsToTellVeterinarian", List.of(AssessmentObservationFormatter.format(r)));
        result.put("followUpQuestions", questions);
        result.put("dataSources", List.of());
        result.put("reviewedSourcesAvailable", false);
        result.put("disclaimer", te ? "ఇది నిర్ధారణ లేదా చికిత్స కాదు. పశువైద్యుడిని సంప్రదించండి."
                : "This is a report of observations, not a diagnosis or treatment. Consult a veterinarian.");
        return result;
    }
    /** Give a concrete, non-treatment next step even without AI consent or knowledge sources. */
    static String reply(AssessmentRequest r, String message) {
        boolean te = "te".equalsIgnoreCase(r.language());
        String text = Objects.toString(r.description(),"").toLowerCase(Locale.ROOT);
        String kind = EmergencyContext.intent(message);
        if ("NO_VET".equals(kind)) return te
                ? "దగ్గరలో పశువైద్యుడు లేకపోతే ప్రభుత్వ పశువైద్యశాలకు ఫోన్ చేసి, అందుబాటులో ఉన్న వైద్యుడి వివరాలు అడగండి. జంతువు లక్షణాలు ఎప్పుడు మొదలయ్యాయో చెప్పండి."
                : "If your usual veterinarian is unavailable, call the government veterinary hospital or another registered veterinarian for phone guidance and a referral. Tell them when the signs began.";
        String action;
        if (text.matches("(?s).*(?:not\\s+(?:at all\\s+)?(?:eat(?:ing|ign)?|feed\\w*)|not\\s+drinking|stopped eating|stopped drinking|refuses? (?:food|feed|water)|no appetite|మేత తినడం లేదు|మేత తినట్లేదు|నీరు తాగడం లేదు|నీళ్లు తాగడం లేదు).*")) {
            action = te
                ? "మేత లేదా నీరు తీసుకోకపోవడం గురించి పశువైద్యుడిని త్వరగా సంప్రదించండి. చివరిసారి ఎప్పుడు తిన్నదో, నీరు తాగిందో చెప్పండి. జంతువు లేవలేకపోతే, శ్వాసలో ఇబ్బంది లేదా స్పృహ లేకపోతే వెంటనే అత్యవసర సహాయం కోరండి."
                : "Contact a veterinarian promptly about the reduced or absent intake. Tell them when the animal last ate and drank. If it cannot stand, has trouble breathing or is unresponsive, seek emergency help immediately.";
        } else {
            action = te
                ? "మీరు తెలిపిన మార్పుల గురించి పశువైద్యుడిని సంప్రదించండి. లక్షణాలు మొదలైన సమయం, పరిస్థితిలో మార్పులు చెప్పండి. తీవ్రమైతే వెంటనే సహాయం కోరండి."
                : "Contact a veterinarian about the reported changes. Share when the signs started and whether they are worsening. Seek urgent help immediately if severe signs develop.";
        }
        if ("PRECAUTIONS".equals(kind) || "ACTION".equals(kind))
            return action + (te ? " పశువైద్యుడి సూచన లేకుండా మందులు ఇవ్వవద్దు." : " Do not give medicines without veterinary instruction.");
        return action;
    }
    static boolean grounded(Map<String,Object> result) {
        return Set.of("GROQ_RAG","OPENAI_RAG","OLLAMA_RAG").contains(Objects.toString(result.get("serviceMode"),""))
            && result.get("dataSources") instanceof List<?> sources && !sources.isEmpty();
    }
    static Map<String,Object> select(AIService ai, AssessmentRequest r, List<String> history) {
        Map<String,Object> selection = ai.selectObservationQuestions(r, history);
        String mode = Objects.toString(selection.get("serviceMode"), "AI_PROVIDER_UNAVAILABLE");
        return build(r, mode, selection);
    }
}