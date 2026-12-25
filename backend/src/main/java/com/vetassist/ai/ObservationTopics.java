package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.*;

/** Descriptive categories only. These labels do not identify a disease or treatment. */
public final class ObservationTopics {
    private record Topic(String key,String en,String te,String pattern) {}
    private static final List<Topic> TOPICS=List.of(
        new Topic("intake","feeding","మేత తీసుకోవడం","\\b(?:eat\\w*|appetite|feed\\w*|fodder)\\b|ఆకలి|మేత"),
        new Topic("water","drinking","నీరు తాగడం","\\b(?:drink\\w*|water)\\b|నీరు|తాగ"),
        new Topic("breathing","breathing","శ్వాస","\\b(?:breath\\w*|breathe|cough\\w*|respirat\\w*)\\b|శ్వాస|ఊపిరి|దగ్గు"),
        new Topic("swelling","swelling","వాపు","\\b(?:swell\\w*|bloat\\w*|swollen|distend\\w*)\\b|ఉబ్బ|వాపు"),
        new Topic("stool","stool changes","మలం మార్పులు","\\b(?:diarrh\\w*|scours|stool|dung)\\b|విరేచన|మలం"),
        new Topic("temperature","temperature","ఉష్ణోగ్రత","\\b(?:fever|temperature|hot)\\b|జ్వరం|ఉష్ణోగ్రత"),
        new Topic("mobility","movement","కదలిక","\\b(?:limp\\w*|walk\\w*|stand\\w*|movement)\\b|నడక|కుంట|నిలబడ"),
        new Topic("skin","skin","చర్మం","\\b(?:skin|rash|itch\\w*)\\b|చర్మ"),
        new Topic("milk","milk production","పాల ఉత్పత్తి","\\b(?:milk|milking)\\b|పాల ఉత్పత్తి|పాలు")
    );
    private ObservationTopics() {}
    private static List<Topic> found(AssessmentRequest r){
        String text=(Objects.toString(r.description(),"")+" "+String.join(" ",Optional.ofNullable(r.symptoms()).orElse(List.of()))).toLowerCase(Locale.ROOT);
        return TOPICS.stream().filter(t->java.util.regex.Pattern.compile(t.pattern()).matcher(text).find()).toList();
    }
    public static Set<String> questions(AssessmentRequest r){
        Set<String> ids=new TreeSet<>();
        for(Topic t:found(r)) switch(t.key()){
            case "intake" -> ids.add("intakeChange");
            case "swelling" -> ids.add("swellingChange");
            case "stool" -> ids.add("stoolChange");
            case "mobility" -> ids.add("movementChange");
            case "skin" -> ids.add("skinChange");
            case "milk" -> ids.add("milkChange");
            default -> { }
        }
        return ids;
    }
    public static String summary(AssessmentRequest r,boolean te){
        List<Topic> topics=found(r);
        if(topics.isEmpty()) return te?"మీ పరిశీలనలు నమోదయ్యాయి. మార్పులు ఎప్పుడు మొదలయ్యాయో చెప్పడం ఉపయోగపడుతుంది."
                :"Your observations are recorded. Timing and changes can help a veterinarian review the case.";
        String names=String.join(", ",topics.stream().map(t->te?t.te():t.en()).toList());
        return te?"మీరు తెలిపిన పరిశీలనల అంశాలు: "+names+". ఇవి కారణాన్ని నిర్ధారించవు."
                :"Your observations cover "+names+". These details do not establish a cause.";
    }
}