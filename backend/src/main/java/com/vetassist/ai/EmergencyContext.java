package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.service.EmergencyDetector;
import java.util.*;
import java.util.regex.Pattern;

/** Conversation routing and contact coordination. Clinical instructions come only from the published catalog. */
public final class EmergencyContext {
    private EmergencyContext() {}
    private static final int FLAGS=Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE;
    private static boolean has(String text,String pattern) {
        return Pattern.compile(pattern,FLAGS).matcher(Objects.toString(text,"")).find();
    }
    public static boolean feverMentioned(String text) {
        if(has(text,"\\b(no|without|not a)\\s+fever\\b|జ్వరం లేదు")) return false;
        return has(text,"\\b(fever|feverish|high temperature)\\b|జ్వరం|జ్వరము");
    }
    public static List<String> additionalObservations(AssessmentRequest r,List<EmergencyDetector.Trigger> triggers) {
        boolean te="te".equalsIgnoreCase(r.language());
        if(triggers.stream().noneMatch(t->t.key().equals("BLOAT")) || !feverMentioned(
                Objects.toString(r.description(),"")+" "+String.join(" ",Optional.ofNullable(r.symptoms()).orElse(List.of())))) return List.of();
        return List.of(te
          ? "పొట్ట వాపుతో పాటు జ్వరం కూడా తెలిపినట్లు ఉంది. కారణం నిర్ధారించడానికి పశువైద్య పరిశీలన అవసరం."
          : "Fever was also reported with the swelling. The cause needs veterinary assessment; do not assume uncomplicated bloat.");
    }
    public static String intent(String text) {
        if(has(text,"\\b(?:no (?:vet|veterinarian|doctor)|(?:vet|veterinarian|doctor).{0,25}(?:unavailable|not available|far)|without (?:a )?(?:vet|veterinarian|doctor)|can't (?:find|reach) (?:a )?(?:vet|veterinarian|doctor))\\b|పశువైద్యుడు.{0,25}(?:లేరు|లేక|అందుబాటులో లే|అందుబాటులో లేకపోతే)|డాక్టర్.{0,25}(?:లేరు|లేక|అందుబాటులో లే|అందుబాటులో లేకపోతే)|వైద్యుడు.{0,25}లేకపోతే")) return "NO_VET";
        if(has(text,"\\b(?:precaution\\w*|avoid|should (?:i|we) not|what not to do)\\b|జాగ్రత్త|చేయకూడదు|చెయ్యకూడదు|నివారించ")) return "PRECAUTIONS";
        if(has(text,"\\b(?:what (?:should|can|do|to|i need to|we need to|i have to|needs to)|first aid|help me|how (?:can|should|do))\\b|ఏమి చేయాలి|ఏం చేయాలి|ఏం చెయ్యాలి|ఏమి చెయ్యాలి|ఎలా సహాయం|ప్రథమ చికిత్స")) return "ACTION";
        if(has(text,"^\\s*(?:what|how|why|when|where|can|should|could|is|are|does|do)\\b|[?？]|ఎలా|ఎందుకు|ఏమిటి|ఏంటి")) return "QUESTION";
        return "OBSERVATION";
    }
    // Keep declarative changes in mixed messages, but never treat hypothetical questions as symptoms.
    public static String observationText(String text) {
        if(text==null) return "";
        String[] parts=text.split("(?i)[;.!\\n]+|,\\s*(?=(?:what|how|why|should|can)\\b|ఏమి|ఏం|ఎలా|ఏ జాగ్రత్త)|\\s+(?=(?:what should|what if|what precautions|what can|what do|what i need to|what we need to|what to do|how can|how should)\\b)");
        List<String> observations=new ArrayList<>();
        for(String part:parts) {
            String p=part.trim(); if(p.isEmpty()) continue;
            String kind=ConversationEngine.intent(p);
            if(has(p,"^\\s*(?:does|do|is)\\s+not\\s+")) kind="OBSERVATION";
            if(Set.of("RECOVERY_REPORTED","DEATH_REPORTED","POSSIBLE_DEATH").contains(kind)) kind="OBSERVATION";
            if(!kind.equals("OBSERVATION")) {
                // A declarative Telugu clause may precede a question in the same message.
                if(has(p,"^(?:ఆవు|గేదె|జంతువు|దాని|పొట్ట|ఇది)") && has(p,"(?:ఉబ్బింది|ఉంది|లేదు|తీసుకోవడం లేదు)") && !p.contains("?")) observations.add(p);
                continue;
            }
            observations.add(p);
        }
        return String.join(". ",observations);
    }
    public static AssessmentRequest withObservation(AssessmentRequest r,String text) {
        String observation=observationText(text);
        String description=Objects.toString(r.description(),"");
        if(!observation.isBlank()) description=description.isBlank()?observation:description+"\n"+observation;
        if(description.length()>3000) description=description.substring(description.length()-3000);
        return new AssessmentRequest(r.animalType(),r.animalName(),r.breed(),r.age(),r.sex(),r.symptoms(),description,
                r.duration(),r.eatingStatus(),r.drinkingStatus(),r.standingNormally(),r.breathingNormal(),r.temperature(),
                r.gettingWorse(),r.otherAnimalsAffected(),r.language(),r.animalId(),r.allowAiProcessing());
    }
    /** Screen the entire new message, including questions about current danger. Questions
     * are not stored as observations; uncertain acute wording is escalated conservatively. */
    public static AssessmentRequest forScreening(AssessmentRequest original,AssessmentRequest updated,String message) {
        if(message==null || message.isBlank()) return updated;
        String description=Objects.toString(updated.description(),"")+Character.toString(10)+message;
        if(description.length()>3000) description=description.substring(description.length()-3000);
        return new AssessmentRequest(updated.animalType(),updated.animalName(),updated.breed(),updated.age(),
            updated.sex(),updated.symptoms(),description,updated.duration(),updated.eatingStatus(),
            updated.drinkingStatus(),updated.standingNormally(),updated.breathingNormal(),updated.temperature(),
            updated.gettingWorse(),updated.otherAnimalsAffected(),updated.language(),updated.animalId(),updated.allowAiProcessing());
    }
    public static boolean deathReported(List<EmergencyDetector.Trigger> triggers) {
        return triggers.stream().anyMatch(t->t.key().equals("DEATH_REPORTED"));
    }
    public static String deathResponse(String language) {
        return "te".equalsIgnoreCase(language)
            ? "మీ జంతువు చనిపోయిందని మీరు తెలిపారు. ఇది చాలా బాధాకరం. ఈ చాట్ మరణాన్ని నిర్ధారించలేదు. వెంటనే పశువైద్యుడిని సంప్రదించి పరిస్థితిని నిర్ధారించమని, తదుపరి చర్యల గురించి సూచనలు ఇవ్వమని అడగండి."
            : "I'm very sorry. You have reported that your animal has died. This chat cannot confirm death. Please contact a veterinarian immediately to confirm the animal's condition and advise on the next steps.";
    }
    public static List<String> focus(String intent) {
        return switch(intent) {
            case "NO_VET" -> List.of("WHEN_NO_VET","CONTACT_TRANSPORT","IMMEDIATE","AVOID","OBSERVE");
            case "PRECAUTIONS" -> List.of("AVOID","OBSERVE","IMMEDIATE","WHEN_NO_VET","CONTACT_TRANSPORT");
            default -> List.of("IMMEDIATE","AVOID","OBSERVE","WHEN_NO_VET","CONTACT_TRANSPORT");
        };
    }
    public static String followUp(AssessmentRequest r,String update,List<EmergencyDetector.Trigger> triggers) {
        return followUp(r,update,triggers,null);
    }
    public static String followUp(AssessmentRequest r,String update,List<EmergencyDetector.Trigger> triggers,Set<String> approved) {
        boolean te="te".equalsIgnoreCase(r.language());
        if(deathReported(triggers)) return deathResponse(r.language());
        String kind=ConversationEngine.intent(update);
        var facts=ConversationEngine.facts(r,List.of());
        String known=ConversationEngine.explain(facts,new ArrayList<>(facts.keySet()),te);
        boolean standing=triggers.stream().anyMatch(t->t.key().equals("STANDING"));
        boolean bloat=triggers.stream().anyMatch(t->t.key().equals("BLOAT"));
        String reply=switch(kind) {
            case "MEMORY" -> known.isBlank()?(te?"ఈ కేసులో నిర్దిష్ట లక్షణాలు నమోదు కాలేదు.":"I have no specific signs recorded for this case yet."):known;
            case "REASON" -> known+" "+(te
                ?"ఈ లక్షణాలకు వేర్వేరు కారణాలు ఉండవచ్చు. కారణాన్ని తెలుసుకోవడానికి అత్యవసర పశువైద్య పరిశీలన అవసరం."
                :"These signs can have different causes. An urgent veterinary examination is needed to distinguish them.");
            case "NO_VET" -> te
                ?"దగ్గరలో వైద్యుడు లేకపోతే ప్రభుత్వ పశువైద్యశాలకు లేదా నమోదిత వైద్యుడికి వెంటనే ఫోన్ చేయండి. ఆన్-కాల్ వైద్యుడిని, అక్కడికే వచ్చే సేవను లేదా సురక్షిత రవాణా రిఫరల్‌ను అడగండి."
                :"Call a government veterinary hospital or another registered vet now. Ask for the on-call clinician, an on-site visit, or a referral and safe transport advice.";
            case "PRECAUTIONS" -> te
                ?"పశువైద్యుడు చెప్పకుండా మందులు ఇవ్వకండి లేదా శరీరంలో పరికరాలు పెట్టకండి. మింగడంలో ఇబ్బంది ఉంటే బలవంతంగా ఆహారం లేదా నీరు ఇవ్వకండి. ఆమోదించిన సూచనలు ఉంటే వాటిని మాత్రమే చూడండి."
                :"Avoid medicines or invasive procedures without direct veterinary guidance. Do not force food or water if swallowing is difficult. Use applicable published precautions if available.";
            case "ACTION" -> te
                ?"ఇది అత్యవసరం. వెంటనే పశువైద్యుడికి ఫోన్ చేసి మీరు గమనించిన మార్పులు, అవి మొదలైన సమయం చెప్పండి. ఆన్-సైట్ సహాయం లేదా రిఫరల్ అడగండి."
                :"This needs urgent veterinary attention. Call now and share when the signs started and how they changed. Ask for an on-site visit or referral.";
            case "GREETING", "CAPABILITIES", "THANKS" -> te
                ?"మీరు తెలిపిన వివరాలను పశువైద్యుడికి చెప్పడంలో సహాయపడతాను. అత్యవసర సహాయం ఆలస్యం చేయవద్దు."
                :"I can help organize the signs for the veterinarian. Please do not delay urgent care.";
            case "QUESTION" -> te
                ?"మీ ప్రశ్నకు ఇక్కడ నిర్ధారణ ఇవ్వలేను. మీరు తెలిపిన లక్షణాలు, మార్పులను పశువైద్యుడికి వివరించి అత్యవసర పరిశీలన అడగండి."
                :"I cannot determine the cause in chat. Tell the veterinarian the reported signs and changes, and ask for urgent assessment.";
            default -> {
                String observation=observationText(update);
                String prefix=observation.isBlank()?"":(te?"కొత్త వివరాలు: ":"New observation: ")
                    +observation.substring(0,Math.min(200,observation.length()))+". ";
                String action=standing?(te
                    ?"నిలబడలేకపోతున్నట్లు వైద్యుడికి చెప్పండి. అక్కడికే అత్యవసర సహాయం కోరండి."
                    :"Tell the vet the animal cannot stand and ask for urgent on-site help.")
                    :bloat?(te
                    ?"పొట్ట వాపు ఎప్పుడు మొదలైందో, పెరుగుతోందో వెంటనే వైద్యుడికి చెప్పండి."
                    :"Tell the vet when the swelling began and whether it is increasing.")
                    :(te?"కొత్త మార్పును ముందటి లక్షణాలతో కలిపి వైద్యుడికి చెప్పండి."
                    :"Share the new change alongside the earlier signs with the veterinarian.");
                yield prefix+action;
            }
        };
        if(feverMentioned(r.description()) && bloat)
            reply+=(te?" జ్వరం కూడా తెలిపినట్లు ఉంది.":" You reported fever as well.");
        if(kind.equals("OBSERVATION") && intent(r.description()).equals("NO_VET"))
            reply+=(te?" ప్రభుత్వ పశువైద్యశాల నుంచి అత్యవసర రిఫరల్ అడగండి."
                :" Call a government veterinary hospital for an urgent referral.");
        if(approved!=null && approved.isEmpty())
            reply+=(te?" ఈ లక్షణాలకు ప్రచురించిన ఆమోదిత ప్రథమ సహాయ సూచనలు లేవు."
                :" No published veterinarian-approved first-aid instructions are available for these signs.");
        return reply;
    }
    /** Fixed, non-clinical questions. Exclude facts already supplied before asking the model to select. */
    public static Set<String> unanswered(AssessmentRequest r,List<EmergencyDetector.Trigger> triggers) {
        String s=(Objects.toString(r.description(),"")+" "+String.join(" ",Optional.ofNullable(r.symptoms()).orElse(List.of()))).toLowerCase(Locale.ROOT);
        Set<String> ids=new LinkedHashSet<>();
        if(!has(s,"\\b(?:yesterday|since|last night|this morning|hours?|days?|minutes?|weeks?)\\b|నిన్న|గంటల|రోజుల|నిమిషాల")
            && (r.duration()==null||r.duration().equalsIgnoreCase("UNKNOWN"))) ids.add("onset");
        if(!has(s,"\\b(?:increas\\w*|wors\\w*|improv\\w*|unchanged|still|stopped)\\b|పెరుగ|మారింది|మెరుగ|ఆగింది")) ids.add("change");
        if(r.breathingNormal()==null && triggers.stream().noneMatch(t->t.key().equals("BREATHING"))
                && !has(s,"breath|breathe|శ్వాస|ఊపిరి|oopiri|upiri")) ids.add("breathing");
        if(r.otherAnimalsAffected()==null && !has(s,"other animals|another animal|ఇతర జంతు|మరో జంతు")) ids.add("others");
        if(r.temperature()==null && !has(s,"\\btemperature\\s*[:=]?\\s*\\d|ఉష్ణోగ్రత\\s*[:=]?\\s*[౦-౯0-9]")) ids.add("temperature");
        return ids;
    }
}
