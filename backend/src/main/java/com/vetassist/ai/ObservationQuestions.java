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
    private static final Map<String,List<String>> EXTRA=Map.ofEntries(
        Map.entry("intakeChange",List.of("How much is the animal eating compared with usual?","మామూలుతో పోలిస్తే జంతువు ఎంత మేత తీసుకుంటోంది?")),
        Map.entry("swellingChange",List.of("Where is the swelling, and has its size changed?","వాపు ఎక్కడ ఉంది? దాని పరిమాణం మారిందా?")),
        Map.entry("stoolChange",List.of("When did the stool change, and how often has it happened?","మలంలో మార్పు ఎప్పుడు మొదలైంది? ఎన్నిసార్లు జరిగింది?")),
        Map.entry("standing",List.of("Can the animal stand and get up normally?","జంతువు సాధారణంగా లేచి నిలబడగలుగుతోందా?")),
        Map.entry("movementChange",List.of("Which movement or leg looks different?","ఏ కదలిక లేదా కాలు భిన్నంగా కనిపిస్తోంది?")),
        Map.entry("skinChange",List.of("Where on the skin did you notice the change?","చర్మంపై మార్పు ఎక్కడ గమనించారు?")),
        Map.entry("milkChange",List.of("When did the milk amount change compared with usual?","మామూలుతో పోలిస్తే పాల పరిమాణం ఎప్పుడు మారింది?")),
        Map.entry("feedChange",List.of("Has the type or amount of feed changed recently?","ఇటీవల మేత రకం లేదా పరిమాణం మారిందా?")),
        Map.entry("heatExposure",List.of("Has the animal been exposed to unusually hot or humid weather?","జంతువు ఎక్కువ వేడి లేదా తేమ ఉన్న వాతావరణంలో ఉందా?")),
        Map.entry("udderSigns",List.of("Have you noticed changes in the milk or udder?","పాలు లేదా పొదుగులో ఏమైనా మార్పులు గమనించారా?")),
        Map.entry("coughDetails",List.of("Is the cough frequent, and when did it begin?","దగ్గు తరచుగా వస్తోందా? ఎప్పుడు మొదలైంది?"))
    );
    private static boolean mentions(String text,String pattern){
        return java.util.regex.Pattern.compile(pattern).matcher(text).find();
    }
    private static final String TIMING="(?<![a-z])(?:yesterday|today|since|last night|this morning|hours?|days?|weeks?)(?![a-z])|నిన్న|ఈ రోజు|ఈరోజు|గంటల|రోజుల|వారం";
    private static final String BREATH="(?<![a-z])(?:breath\\w*|breathe|respirat\\w*|oopiri|upiri)(?![a-z])|శ్వాస|ఊపిరి";
    private static final String DRINK="(?<![a-z])(?:drink\\w*|water)(?![a-z])|నీరు|తాగ";
    public static Set<String> available(AssessmentRequest r) {
        Set<String> ids = new LinkedHashSet<>(ObservationTopics.questions(r));
        ids.add("change");
        String description=Objects.toString(r.description(),"").toLowerCase(Locale.ROOT);
        if ((r.duration() == null || r.duration().isBlank() || r.duration().equalsIgnoreCase("unknown")) && !mentions(description,TIMING)) ids.add("onset");
        if (r.eatingStatus() == null || r.eatingStatus().isBlank() || r.eatingStatus().equalsIgnoreCase("unknown")) ids.add("eating");
        if ((r.drinkingStatus() == null || r.drinkingStatus().isBlank() || r.drinkingStatus().equalsIgnoreCase("unknown")) && !mentions(description,DRINK)) ids.add("drinking");
        if (r.standingNormally() == null && !mentions(description,"stand|rise|get up|నిలబడ|లేవ|levat|nilabad")) ids.add("standing");
        if (mentions(description,"(?:not|never|stopped|refuses?)\\s+(?:at all\\s+)?(?:eat|feed)|no appetite|తినడం లేదు|తినట్లేదు")) {
            ids.remove("eating"); ids.remove("intakeChange");
        }
        if (r.temperature() == null) ids.add("temperature");
        if (r.otherAnimalsAffected() == null) ids.add("others");
        if (r.breathingNormal() == null && !mentions(description,BREATH)) ids.add("breathing");
        return ids;
    }
    public static String text(String id, boolean telugu) {
        return TEXT.getOrDefault(id,EXTRA.get(id)).get(telugu ? 1 : 0);
    }
}
