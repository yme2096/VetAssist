package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Deterministic emergency-only response. It must never call an external or local model. */
public final class EmergencyGuidance {
    private EmergencyGuidance() { }

    public static Map<String, Object> forAssessment(AssessmentRequest request) {
        boolean telugu = "te".equalsIgnoreCase(request.language());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("serviceMode", "EMERGENCY_RULES");
        response.put("language", telugu ? "te" : "en");
        response.put("riskLevel", "EMERGENCY");
        response.put("summary", telugu
                ? "అత్యవసర సూచనలు గుర్తించబడ్డాయి. AI సమాధానం కోసం వేచి ఉండకుండా వెంటనే పశువైద్యుడిని లేదా స్థానిక అత్యవసర జంతు సేవను సంప్రదించండి. ఇది నిర్ధారణ కాదు."
                : "Emergency warning signs were detected. Contact a veterinarian or local emergency animal service now; do not wait for an AI response. This is not a diagnosis.");
        response.put("possibleConcerns", List.of());
        response.put("immediateActions", telugu
                ? List.of("వెంటనే పశువైద్య సహాయం కోసం ఫోన్ చేయండి.", "జంతువును సురక్షితంగా, ప్రశాంతంగా ఉంచండి.", "జంతువు సురక్షితంగా మింగగలిగితే మాత్రమే శుభ్రమైన నీటిని అందించండి.")
                : List.of("Call a veterinarian for immediate help.", "Keep the animal safe and as calm as possible.", "Offer clean water only if the animal can swallow safely."));
        response.put("preventivePrecautions", List.of());
        response.put("thingsToAvoid", telugu
                ? List.of("వైద్యుని సూచన లేకుండా మందులు లేదా మోతాదులు ఇవ్వకండి.", "మింగలేకపోతే బలవంతంగా ఆహారం లేదా నీరు ఇవ్వకండి.")
                : List.of("Do not give medicines or doses without veterinary instruction.", "Do not force food or water if swallowing is difficult."));
        response.put("warningSigns", telugu
                ? List.of("ఇప్పటికే గుర్తించిన అత్యవసర లక్షణాలకు తక్షణ పశువైద్య సహాయం అవసరం.")
                : List.of("The detected emergency signs require immediate veterinary attention."));
        response.put("untilVetArrives", telugu
                ? List.of("లక్షణాలు మొదలైన సమయాన్ని, చేసిన మార్పులను పశువైద్యుడికి తెలియజేయండి.")
                : List.of("Tell the veterinarian when the signs began and what has changed."));
        response.put("followUpQuestions", List.of());
        response.put("vetRecommendation", "EMERGENCY");
        response.put("dataSources", List.of());
        response.put("disclaimer", telugu
                ? "ఇది నియమాల ఆధారిత అత్యవసర హెచ్చరిక మాత్రమే; నిర్ధారణ కాదు. వెంటనే పశువైద్యుడిని సంప్రదించండి."
                : "This is a rule-based emergency alert, not a diagnosis. Contact a veterinarian immediately.");
        return response;
    }
}
