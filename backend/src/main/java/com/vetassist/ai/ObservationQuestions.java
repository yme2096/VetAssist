package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.*;

/** Non-clinical questions. The provider may select identifiers only, never clinical instructions. */
public final class ObservationQuestions {
    private ObservationQuestions() {}
    private static final Map<String, List<String>> TEXT = Map.of(
        "onset", List.of("When did you first notice this?", "ఇది మొదట ఎప్పుడు గమనించారు?"),
        "change", List.of("What has changed since you first noticed it?", "మొదట గమనించినప్పటి నుంచి ఏమి మారింది?"),
        "eating", List.of("Is the animal eating as usual?", "జంతువు మామూలుగా మేత తీసుకుంటోందా?"),
        "drinking", List.of("Is the animal drinking as usual?", "జంతువు మామూలుగా నీరు తాగుతోందా?"),
        "temperature", List.of("Have you measured the animal's temperature? If so, what was it?", "జంతువు ఉష్ణోగ్రత కొలిచారా? కొలిస్తే ఎంత?"),
        "others", List.of("Are any other animals showing similar signs?", "ఇతర జంతువుల్లో కూడా ఇలాంటి లక్షణాలు ఉన్నాయా?"),
        "breathing", List.of("Has the animal's breathing changed?", "జంతువు శ్వాసలో ఏమైనా మార్పు ఉందా?")
    );
    public static Set<String> available(AssessmentRequest r) {
        Set<String> ids = new TreeSet<>();
        ids.add("change");
        if (r.duration() == null || r.duration().isBlank() || r.duration().equalsIgnoreCase("unknown")) ids.add("onset");
        if (r.eatingStatus() == null || r.eatingStatus().isBlank()) ids.add("eating");
        if (r.drinkingStatus() == null || r.drinkingStatus().isBlank()) ids.add("drinking");
        if (r.temperature() == null) ids.add("temperature");
        if (r.otherAnimalsAffected() == null) ids.add("others");
        if (r.breathingNormal() == null) ids.add("breathing");
        return ids;
    }
    public static String text(String id, boolean telugu) {
        return TEXT.get(id).get(telugu ? 1 : 0);
    }
}
