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
        List<String> questions = new ArrayList<>();
        List<String> keys = triggers.stream().map(EmergencyDetector.Trigger::key).toList();
        if (keys.contains("BLOAT")) questions.add(telugu
                ? "వాపు ఎక్కడ కనిపిస్తోంది? ఎప్పుడు మొదలైంది? వేగంగా పెరుగుతోందా? శ్వాసలో మార్పు ఉందా?"
                : "Where is the swelling, when did it start, and is it increasing quickly? Has breathing changed?");
        if (!EmergencyContext.additionalObservations(request,triggers).isEmpty()) questions.add(telugu
                ? "జ్వరం కొలిచారా? కొలిచిన విలువ, యూనిట్, సమయం మీకు తెలుసా?"
                : "Was the temperature measured? If so, what were the value, unit and time?");
        if (keys.contains("BREATHING")) questions.add(telugu
                ? "జంతువు ఇప్పుడు సాధారణంగా శ్వాస తీసుకుంటోందా? మార్పు ఎప్పుడు మొదలైంది?"
                : "Is the animal breathing normally right now? When did the change begin?");
        if (keys.contains("CHOKING")) questions.add(telugu
                ? "గొంతులో ఏదైనా ఇరుక్కున్నట్లు ఎప్పుడు గమనించారు?"
                : "When did you first notice the possible choking?");
        if (keys.contains("CALVING")) questions.add(telugu
                ? "ప్రసవ ప్రయత్నం ఎప్పుడు మొదలైంది? మీరు ఏ మార్పులు గమనించారు?"
                : "When did the calving effort begin, and what changes have you observed?");
        if (keys.contains("POISONING")) questions.add(telugu
                ? "ఏ పదార్థం తిన్నదో లేదా తాకిందో, ఎప్పుడు జరిగిందో మీకు తెలుసా? ప్యాకేజీ ఉంటే ఉంచండి."
                : "Do you know what substance was eaten or contacted, and when? Keep its package if available.");
        if (keys.contains("SEIZURE")) questions.add(telugu
                ? "ఇది ఎప్పుడు జరిగింది, సుమారు ఎంతసేపు కొనసాగింది, మళ్లీ జరిగిందా?"
                : "When did it happen, about how long did it last, and has it happened again?");
        if (keys.contains("BLEEDING") || keys.contains("INJURY")) questions.add(telugu
                ? "గాయం ఎప్పుడు జరిగింది, ఎక్కడ ఉంది, రక్తస్రావం కొనసాగుతోందా?"
                : "When did the injury occur, where is it, and is bleeding continuing?");
        if (Boolean.TRUE.equals(request.otherAnimalsAffected()) || keys.contains("OUTBREAK")) questions.add(telugu
                ? "ఇలాంటి లక్షణాలు ఉన్న జంతువులు ఎన్ని?"
                : "How many other animals have similar signs?");
        if (questions.isEmpty()) questions.add(telugu
                ? "ఈ సూచనలను మొదట ఎప్పుడు గమనించారు, అప్పటి నుంచి ఏమి మారింది?"
                : "When were these signs first noticed, and what has changed since then?");
        questions.add(telugu
                ? "ఈ వివరాలను సేకరించడం కోసం పశువైద్యుడిని సంప్రదించడం ఆలస్యం చేయకండి."
                : "Do not delay contacting the veterinarian to collect these details.");
        return List.copyOf(questions);
    }
}
