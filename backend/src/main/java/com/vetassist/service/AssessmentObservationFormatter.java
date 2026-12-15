package com.vetassist.service;

import com.vetassist.dto.AssessmentRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Converts the structured initial report into a farmer-readable transcript line. */
final class AssessmentObservationFormatter {
    private static final Map<String,String> TELUGU_SPECIES = Map.of(
            "Cow", "ఆవు", "Buffalo", "గేదె", "Calf", "దూడ", "Goat", "మేక",
            "Sheep", "గొర్రె", "Poultry", "కోళ్లు", "Dog", "కుక్క", "Other", "ఇతర");
    private static final Map<String,String> TELUGU_SIGNS = Map.ofEntries(
            Map.entry("Fever", "జ్వరం"), Map.entry("Cough", "దగ్గు"), Map.entry("Difficulty breathing", "శ్వాస తీసుకోవడంలో ఇబ్బంది"),
            Map.entry("Diarrhea", "విరేచనాలు"), Map.entry("Vomiting", "వాంతులు"), Map.entry("Loss of appetite", "ఆకలి తగ్గడం"),
            Map.entry("Weakness", "బలహీనత"), Map.entry("Excessive salivation", "అధిక లాలాజలం"), Map.entry("Swelling", "వాపు"),
            Map.entry("Wound", "గాయం"), Map.entry("Limping", "కుంటడం"), Map.entry("Skin problems", "చర్మ సమస్యలు"),
            Map.entry("Eye problems", "కంటి సమస్యలు"), Map.entry("Nasal discharge", "ముక్కు స్రావం"),
            Map.entry("Reduced milk production", "పాల ఉత్పత్తి తగ్గడం"), Map.entry("Abnormal behavior", "అసాధారణ ప్రవర్తన"), Map.entry("Other", "ఇతర"));

    private AssessmentObservationFormatter() { }

    static String format(AssessmentRequest request) {
        boolean telugu = "te".equalsIgnoreCase(request.language());
        String species = request.animalType() == null ? "" : request.animalType();
        if (telugu) species = TELUGU_SPECIES.getOrDefault(species, species);
        String first = request.animalName() == null || request.animalName().isBlank()
                ? species : request.animalName() + " (" + species + ")";
        List<String> details = new ArrayList<>();
        details.add(first);
        if (request.symptoms() != null) for (String symptom : request.symptoms())
            details.add(telugu ? TELUGU_SIGNS.getOrDefault(symptom, symptom) : symptom);
        if (request.description() != null && !request.description().isBlank()) details.add(request.description().trim());
        return String.join(" — ", details);
    }
}
