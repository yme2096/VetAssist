package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Restricted demonstration response. Personalizes only by restating farmer-provided observations
 * and suggesting what to tell a veterinarian. It must not infer possible diagnoses.
 */
@Service
@ConditionalOnProperty(name = "vetassist.demo-mode", havingValue = "true", matchIfMissing = true)
public class SafeDemoAIService implements AIService {
    @Override
    public Map<String, Object> analyze(AssessmentRequest request, boolean emergency) {
        boolean telugu = "te".equalsIgnoreCase(request.language());
        String risk = emergency ? "EMERGENCY"
                : Boolean.TRUE.equals(request.gettingWorse()) ? "HIGH" : "MODERATE";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serviceMode", "DEMO_RULE_BASED");
        result.put("language", telugu ? "te" : "en");
        result.put("riskLevel", risk);
        result.put("vetRecommendation", emergency ? "EMERGENCY"
                : Boolean.TRUE.equals(request.gettingWorse()) ? "URGENT" : "RECOMMENDED");
        result.put("summary", summary(request, telugu));
        result.put("immediateActions", telugu
                ? List.of("జంతువును సురక్షితంగా, ప్రశాంతంగా ఉంచండి.",
                        "జంతువు సాధారణంగా మింగగలిగితే శుభ్రమైన నీరు అందుబాటులో ఉంచండి.")
                : List.of("Keep the animal in a safe, calm place.",
                        "Make clean water available if the animal can swallow normally."));
        result.put("thingsToAvoid", telugu
                ? List.of("పశువైద్యుడు చెప్పకపోతే మందులు లేదా మోతాదులు ఇవ్వకండి.",
                        "మింగడంలో ఇబ్బంది ఉంటే బలవంతంగా ఆహారం లేదా నీరు ఇవ్వకండి.")
                : List.of("Do not give medicines or doses unless a veterinarian instructs you.",
                        "Do not force food or water if swallowing is difficult."));
        result.put("followUpQuestions", followUpQuestions(request, telugu));
        result.put("observationsToTellVeterinarian", observations(request, telugu));
        result.put("dataSources", List.of());
        result.put("disclaimer", telugu
                ? "డెమో మాత్రమే: ఇది AI విశ్లేషణ, నిర్ధారణ లేదా చికిత్స కాదు. మీ వివరాలను అర్హత కలిగిన పశువైద్యుడితో పంచుకోండి."
                : "Demonstration only: this is not AI analysis, a diagnosis, or treatment. Share these details with a qualified veterinarian.");
        return result;
    }

    private static String summary(AssessmentRequest request, boolean telugu) {
        List<String> reported = new ArrayList<>();
        if (request.symptoms() != null) {
            for (String symptom : request.symptoms()) reported.add(telugu ? translate(symptom) : symptom);
        }
        if (request.description() != null && !request.description().isBlank()) {
            reported.add(request.description().trim());
        }
        String observations = reported.isEmpty()
                ? (telugu ? "ఇతర వివరాలు" : "the submitted observations")
                : String.join(", ", reported);
        String animal = request.animalName() == null || request.animalName().isBlank()
                ? request.animalType() : request.animalName() + " (" + request.animalType() + ")";
        if (telugu) {
            return animal + " కోసం మీరు " + observations + " అని తెలిపారు. ఈ డెమో కారణాన్ని గుర్తించదు; లక్షణాలు కొనసాగినా లేదా తీవ్రమైనా పశువైద్యుడిని సంప్రదించండి.";
        }
        return "For " + animal + ", you reported " + observations
                + ". This demonstration does not identify a cause. Contact a veterinarian if signs persist or worsen.";
    }

    private static List<String> followUpQuestions(AssessmentRequest request, boolean telugu) {
        String signs = ((request.symptoms() == null ? "" : String.join(" ", request.symptoms()))
                + " " + (request.description() == null ? "" : request.description())).toLowerCase(Locale.ROOT);
        List<String> questions = new ArrayList<>();
        if (containsAny(signs, "cough", "దగ్గు")) questions.add(telugu
                ? "దగ్గు ఎప్పుడు మొదలైంది? ఎంత తరచుగా వస్తోంది?"
                : "When did the cough begin, and how often is it happening?");
        if (containsAny(signs, "diarrhea", "loose motion", "విరేచన")) questions.add(telugu
                ? "విరేచనాలు ఎప్పుడు మొదలయ్యాయి? అవి ఎంత తరచుగా వస్తున్నాయి?"
                : "When did the diarrhea begin, and how often is it occurring?");
        if (containsAny(signs, "loss of appetite", "not eating", "ఆకలి", "తినడం లేదు")) questions.add(telugu
                ? "చివరిసారిగా ఎప్పుడు తిన్నది లేదా నీరు తాగింది?"
                : "When did the animal last eat or drink?");
        if (containsAny(signs, "wound", "bleeding", "గాయం", "రక్తస్రావ")) questions.add(telugu
                ? "గాయం ఎప్పుడు గమనించారు, అప్పటి నుంచి ఏమి మారింది?"
                : "When was the wound first noticed, and what has changed since?");
        if (questions.isEmpty()) questions.add(telugu
                ? "లక్షణాలు ఎప్పుడు మొదలయ్యాయి? అప్పటి నుంచి ఏమి మారింది?"
                : "When did the signs begin, and what has changed since then?");
        questions.add(telugu
                ? "పశువైద్యుడిని సంప్రదించడానికి ఈ సమాధానాల కోసం వేచి ఉండకండి."
                : "Do not wait to contact a veterinarian while gathering these details.");
        return List.copyOf(questions);
    }

    private static List<String> observations(AssessmentRequest request, boolean telugu) {
        List<String> result = new ArrayList<>();
        if (request.symptoms() != null && !request.symptoms().isEmpty()) {
            result.add((telugu ? "లక్షణాలు: " : "Symptoms: ")
                    + String.join(", ", request.symptoms().stream().map(s -> telugu ? translate(s) : s).toList()));
        }
        if (request.description() != null && !request.description().isBlank()) {
            result.add((telugu ? "మీ వివరణ: " : "Your description: ") + request.description().trim());
        }
        if (request.duration() != null) result.add((telugu ? "వ్యవధి: " : "Duration: ") + request.duration().replace('_', ' '));
        if (request.temperature() != null) result.add((telugu ? "కొలిచిన ఉష్ణోగ్రత: " : "Measured temperature: ") + request.temperature());
        if (Boolean.TRUE.equals(request.otherAnimalsAffected())) result.add(telugu
                ? "ఇతర జంతువులకూ ఇలాంటి లక్షణాలు ఉన్నాయి." : "Other animals have similar signs.");
        return List.copyOf(result);
    }

    private static String translate(String symptom) {
        return switch (symptom.toLowerCase(Locale.ROOT)) {
            case "fever" -> "జ్వరం";
            case "cough" -> "దగ్గు";
            case "difficulty breathing" -> "శ్వాసలో ఇబ్బంది";
            case "diarrhea" -> "విరేచనాలు";
            case "vomiting" -> "వాంతులు";
            case "loss of appetite" -> "ఆకలి తగ్గడం";
            case "weakness" -> "నీరసం";
            case "excessive salivation" -> "అధిక లాలాజలం";
            case "swelling" -> "వాపు";
            case "wound" -> "గాయం";
            case "limping" -> "కుంటడం";
            case "skin problems" -> "చర్మ సమస్యలు";
            case "eye problems" -> "కంటి సమస్యలు";
            case "nasal discharge" -> "ముక్కు స్రావం";
            case "reduced milk production" -> "పాల ఉత్పత్తి తగ్గడం";
            case "abnormal behavior" -> "అసాధారణ ప్రవర్తన";
            default -> symptom;
        };
    }

    private static boolean containsAny(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }
}
