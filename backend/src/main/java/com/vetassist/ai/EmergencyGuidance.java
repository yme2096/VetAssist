package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.service.EmergencyDetector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immediate deterministic emergency message. No provider, retrieval, or network work is allowed here. */
public final class EmergencyGuidance {
    private EmergencyGuidance() { }

    public static Map<String, Object> forAssessment(
            AssessmentRequest request, List<EmergencyDetector.Trigger> triggers) {
        boolean telugu = "te".equalsIgnoreCase(request.language());
        List<String> triggerLabels = triggers.stream().map(t -> t.label(request.language())).toList();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("serviceMode", "EMERGENCY_RULES");
        response.put("language", telugu ? "te" : "en");
        response.put("riskLevel", "EMERGENCY");
        String observations = String.join(", ", triggerLabels);
        response.put("summary", telugu
                ? "మీరు తెలిపిన అత్యవసర సూచనలు: " + observations + ". AI కోసం వేచి ఉండకుండా వెంటనే పశువైద్యుడిని సంప్రదించండి. ఇది నిర్ధారణ కాదు."
                : "Your submitted observations triggered this emergency warning: " + observations
                        + ". Contact a veterinarian now; do not wait for AI. This is not a diagnosis.");
        response.put("triggeredObservations", triggerLabels);
        response.put("triggerKeys", triggers.stream().map(EmergencyDetector.Trigger::key).toList());
        response.put("additionalObservations", EmergencyContext.additionalObservations(request,triggers));
        response.put("immediateActions", telugu
                ? List.of("వెంటనే పశువైద్యుడికి ఫోన్ చేయండి లేదా సమీప పశువైద్య సేవను సంప్రదించండి.",
                        "జంతువును సురక్షితంగా, ప్రశాంతంగా ఉంచండి; అత్యవసర లక్షణం మరింత తీవ్రమైతే దూరంగా ఉండండి.")
                : List.of("Call a veterinarian or nearby animal-health service now.",
                        "Keep the animal in a safe, calm place; keep yourself safe if the signs worsen."));
        response.put("thingsToAvoid", telugu
                ? List.of("పశువైద్యుడు చెప్పకపోతే మందులు లేదా మోతాదులు ఇవ్వకండి.",
                        "మింగడంలో ఇబ్బంది ఉంటే బలవంతంగా ఆహారం లేదా నీరు ఇవ్వకండి.")
                : List.of("Do not give medicines or doses unless a veterinarian instructs you.",
                        "Do not force food or water if swallowing is difficult."));
        response.put("untilVetArrives", telugu
                ? List.of("లక్షణాలు మొదలైన సమయం, మార్పులు, మరియు ఇతర జంతువుల వివరాలను పశువైద్యుడికి చెప్పండి.")
                : List.of("Tell the veterinarian when the signs began, what changed, and whether other animals are affected."));
        response.put("observationsToTellVeterinarian", observationsToTellVeterinarian(request, triggerLabels, telugu));
        response.put("followUpQuestions", followUpQuestions(request, triggers, telugu));
        response.put("vetRecommendation", "EMERGENCY");
        response.put("dataSources", List.of());
        if (EmergencyContext.deathReported(triggers)) {
            response.put("reportedDeath", true);
            response.put("summary", EmergencyContext.deathResponse(request.language()));
            response.put("followUpQuestions", List.of());
            response.put("immediateActions", List.of());
            response.put("thingsToAvoid", List.of());
            response.put("untilVetArrives", List.of());
        }
        response.put("disclaimer", telugu
                ? "ఇది నియమాల ఆధారిత అత్యవసర హెచ్చరిక మాత్రమే; నిర్ధారణ లేదా చికిత్స కాదు. వెంటనే పశువైద్యుడిని సంప్రదించండి."
                : "This is an immediate rule-based warning, not a diagnosis or treatment. Contact a veterinarian now.");
        return response;
    }

    private static List<String> observationsToTellVeterinarian(
            AssessmentRequest r, List<String> triggers, boolean telugu) {
        List<String> details = new ArrayList<>();
        details.add((telugu ? "హెచ్చరికకు కారణమైన వివరాలు: " : "Emergency observations: ") + String.join(", ", triggers));
        if (r.symptoms() != null && !r.symptoms().isEmpty()) {
            details.add((telugu ? "ఎంచుకున్న లక్షణాలు: " : "Selected symptoms: ")
                    + String.join(", ", r.symptoms()));
        }
        if (r.description() != null && !r.description().isBlank()) {
            details.add((telugu ? "మీ వివరణ: " : "Your description: ") + r.description().trim());
        }
        if (r.duration() != null && !r.duration().isBlank()) {
            details.add((telugu ? "లక్షణాల వ్యవధి: " : "Duration: ") + r.duration().replace('_', ' '));
        }
        if (r.temperature() != null) {
            details.add((telugu ? "కొలిచిన ఉష్ణోగ్రత: " : "Measured temperature: ") + r.temperature());
        }
        if (Boolean.TRUE.equals(r.otherAnimalsAffected())) {
            details.add(telugu ? "ఇతర జంతువులకూ ఇలాంటి లక్షణాలు ఉన్నాయి." : "Other animals have similar signs.");
        }
        return List.copyOf(details);
    }

    private static List<String> followUpQuestions(
            AssessmentRequest request, List<EmergencyDetector.Trigger> triggers, boolean telugu) {
        // Already reported signs are not asked for again. These are optional coordination
        // questions and must never delay contact with a veterinarian.
        var available=EmergencyContext.unanswered(request,triggers);
        List<String> result=new ArrayList<>();
        var keys=triggers.stream().map(EmergencyDetector.Trigger::key).toList();
        String description=java.util.Objects.toString(request.description(),"").toLowerCase(java.util.Locale.ROOT);
        if(keys.contains("POISONING") && !description.matches("(?s).*(?:ate |eaten |substance|pesticide|chemical|పదార్థం|పురుగుమందు).*"))
            result.add(telugu?"ఏ పదార్థం తిన్నదో లేదా తాకిందో, ఎప్పుడు జరిగిందో తెలుసా?":"Do you know what substance was eaten or contacted, and when?");
        if(keys.contains("BLOAT") && available.contains("change"))
            result.add(telugu?"పొట్ట వాపు పెరుగుతోందా?":"Is the swelling increasing?");
        List<String> order=new ArrayList<>();
        if(EmergencyContext.feverMentioned(request.description())) order.add("temperature");
        order.addAll(List.of("onset","change","breathing","others","temperature"));
        order.stream().filter(available::contains).distinct()
            .map(id->ObservationQuestions.text(id,telugu)).filter(q->!result.contains(q))
            .limit(Math.max(0,3-result.size())).forEach(result::add);
        if(result.isEmpty()) return List.of();
        result.add(telugu?"ఈ వివరాలను సేకరించడం కోసం పశువైద్యుడిని సంప్రదించడం ఆలస్యం చేయకండి."
            :"Do not delay contacting the veterinarian to collect these details.");
        return List.copyOf(result);
    }
}
