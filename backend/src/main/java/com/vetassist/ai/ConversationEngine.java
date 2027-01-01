package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.*;
import java.util.regex.Pattern;

/** Local, non-diagnostic conversation state. Emergency screening is independent. */
public final class ConversationEngine {
    private ConversationEngine() {}
    private static final int FLAGS=Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE;
    private static boolean has(String s,String p){return Pattern.compile(p,FLAGS).matcher(s).find();}
    private record Signal(String field,String value,String pattern) {}
    private static final List<Signal> SIGNALS=List.of(
        new Signal("feeding","refusing","\\b(?:not (?:eating|feeding)|won't eat|will not eat|refus\\w* (?:food|feed)|eats nothing)\\b|తినడం లేదు|తినటం లేదు|మేత తినడం లేదు|tinatledu|thinatledu"),
        new Signal("feeding","reduced","\\b(?:eat\\w* (?:less|little|poorly)|reduced appetite|off (?:its|feed)|not eating much)\\b|ఆకలి తగ్గ|తక్కువగా (?:మేత )?తింట|aakali tagg|takkuva tint"),
        new Signal("feeding","normal","\\b(?:eat\\w* (?:normally|normal|as usual|again|well)|appetite (?:is )?(?:normal|back))\\b|మామూలుగా (?:మేత )?తింట|సాధారణంగా తింట|mamuluga tint|normal ga tint"),
        new Signal("water","refusing","\\b(?:not drinking|won't drink|will not drink|drinking nothing)\\b|నీరు (?:కూడా )?తాగడం లేదు|నీళ్లు (?:కూడా )?తాగడం లేదు|నీరు తాగట్లేదు|నీళ్లు తాగట్లేదు|(?:neellu|neeru) (?:tagatledu|taagatledu)|tagadam ledu"),
        new Signal("water","reduced","\\b(?:drinking less|reduced water intake)\\b|తక్కువగా నీరు తాగ|neellu takkuva"),
        new Signal("water","normal","\\b(?:drinking (?:normally|normal|as usual|well)|drinks? normally)\\b|మామూలుగా నీరు తాగ|సాధారణంగా నీరు తాగ|నీరు మామూలుగా తాగ|నీళ్లు మామూలుగా తాగ|నీరు సాధారణంగా తాగ|నీళ్లు సాధారణంగా తాగ|neellu (?:normal ga|mamuluga) tag"),
        new Signal("standing","unable","\\b(?:cannot stand|can't stand|unable to stand|not able to stand|won't stand)\\b|నిలబడలేక|నిలబడటం లేదు|nilabadalek|nilabadatledu"),
        new Signal("breathing","distress","\\b(?:not breathing|not taking breath|struggling to breathe|cannot breathe|can't breathe|breathing stopped)\\b|ఊపిరి తీసుకోవడం లేదు|శ్వాస తీసుకోవడం లేదు|oopiri (?:adatledu|teesukovadam ledu|tisukovadam ledu)"),
        new Signal("swelling","present","\\b(?:stomach|belly|abdomen|flank).{0,24}(?:swollen|bloated|swelling|bloat)\\b|పొట్ట (?:బాగా )?ఉబ్బ|కడుపు (?:బాగా )?ఉబ్బ|(?:kadupu|potta) (?:baaga )?ubb"),
        new Signal("digestive","diarrhea","\\b(?:diarrh(?:ea|oea)|loose (?:stool|motion)|watery (?:stool|dung))\\b|విరేచన|నీళ్ల విరేచన|virechan"),
        new Signal("respiratory","cough","\\b(?:cough\\w*|nasal discharge|runny nose)\\b|దగ్గు|ముక్కు కార|daggu"),
        new Signal("udder","changed","\\b(?:udder|teat).{0,24}(?:swollen|hot|painful|hard)|\\b(?:milk).{0,20}(?:clots|flakes|blood)\\b|పొదుగు.{0,15}(?:వాపు|వాపింది)|పాలలో రక్తం"),
        new Signal("milk","reduced","\\b(?:less milk|reduced milk|milk (?:yield|production).{0,15}(?:drop|reduc|less)|milk has dropped)\\b|పాలు తగ్గ|పాల దిగుబడి తగ్గ|paalu tagg"),
        new Signal("mobility","limping","\\b(?:limp\\w*|lame|lameness)\\b|కుంటుత|కుంటుతోంది|kuntut"),
        new Signal("skin","changed","\\b(?:skin rash|itchy|skin lesions|hair loss|skin lumps)\\b|చర్మం మీద|దురద|జుట్టు రాల"),
        new Signal("heat","exposure","\\b(?:heat stress|hot weather|extreme heat|overheat\\w*)\\b|ఎండలో|వేడి ఎక్కువ|enda ekkuva"),
        new Signal("temperature","fever","\\b(?:fever|feverish)\\b|జ్వరం|jvaram|jwaram"),
        new Signal("timing","yesterday","\\byesterday\\b|నిన్న|\\bninna\\b"),
        new Signal("timing","last night","\\blast night\\b|నిన్న రాత్రి|\\bninna rathri\\b"),
        new Signal("course","worsening","\\b(?:worsen\\w*|getting worse|more swollen|now cannot|now can't)\\b|పెరుగుతోంది|మరింత తీవ్రమ|perugutondi"),
        new Signal("course","improving","\\b(?:again|recover\\w*|improv\\w*|back to normal)\\b|కోలుకుంట|మెరుగ|మళ్లీ|malli")
    );
    public static String intent(String text) {
        String s=Objects.toString(text,"").toLowerCase(Locale.ROOT);
        if(has(s,"^\\s*(?:hi|hello|hey|good (?:morning|evening)|namaste|నమస్కారం|హలో|హాయ్|namaskaram)[!.\\s]*$")) return "GREETING";
        if(has(s,"what can (?:you|this (?:app|assistant)) do|how (?:can|do) you help|మీరు ఏమి చేయగల|మీ సహాయం|meeru em cheyagal")) return "CAPABILITIES";
        if(has(s,"\\b(?:do you remember|what (?:did|have) i (?:tell|say|told|said)|recall (?:what|my))\\b|నేను (?:ముందు|ఇంతకు ముందు) చెప్ప|గుర్తుందా|gurthunda")) return "MEMORY";
        if(has(s,"^\\s*(?:why|what (?:could|might) be (?:the )?cause|what is causing|what could cause)|ఎందుకు|enduku")) return "REASON";
        if(has(s,"\\b(?:not dead|not died|has not died|didn.t die|is alive)\\b|చనిపోలేదు")) return "OBSERVATION";
        if(has(s,"\\b(?:might be dead|may be dead|not sure.*(?:dead|died)|is (?:it|she|he|my cow) dead)\\b|చనిపోయిందా|మరణించిందా")) return "POSSIBLE_DEATH";
        if(has(s,"\\b(?:died|dead|passed away|has died|is no more)\\b|చనిపోయింది|చనిపోయాడు|మరణించింది|chanipoy|maraninch")) return "DEATH_REPORTED";
        if(has(s,"\\b(?:eating normally again|eating again|recovered|back to normal|better now)\\b|మళ్లీ (?:మేత )?తింట|కోలుకుంది|మామూలుగా తింట|malli tint")) return "RECOVERY_REPORTED";
        if(has(s,"(?:emi|em|emiti) (?:cheyali|cheyyali|cheyali|cheyyaali)|(?:ippudu|ipudu) em chey|em cheyali")) return "ACTION";
        if(has(s,"(?:doctor|vet|veterinary) (?:daggara|deggara|dorakadam ledu)|vet leru|doctor leru")) return "NO_VET";
        if(has(s,"jagrattalu|jagratha|em cheyakudadu")) return "PRECAUTIONS";
        if(has(s,"^\\s*(?:hi|hello|hey|namaste|namaskaram|నమస్కారం)[!.,\\s]*$")) return "GREETING";
        if(has(s,"^\\s*(?:thank you|thanks|thankyou|ధన్యవాదాలు)[!.,\\s]*$")) return "THANKS";
        if(has(s,"^\\s*(?:what can you do|how can you help|how does (?:this|vetassist) work|who are you)[?!.\\s]*$|మీరు ఏమి చేయగలరు")) return "CAPABILITIES";
        if(has(s,"^\\s*(?:why|what causes|what could cause|what is the cause)|ఎందుకు|కారణం ఏమిటి")) return "CAUSE";
        return EmergencyContext.intent(s);
    }
    public static Map<String,String> facts(AssessmentRequest r,List<Map<String,String>> messages) {
        Map<String,String> facts=new LinkedHashMap<>();
        if(r.age()!=null) facts.put("age",r.age().toString());
        if(r.animalType()!=null) facts.put("species",r.animalType());
        if(Boolean.TRUE.equals(r.standingNormally())) facts.put("standing","normal");
        if(Boolean.TRUE.equals(r.breathingNormal())) facts.put("breathing","normal");
        if(Boolean.FALSE.equals(r.breathingNormal())) facts.put("breathing","distress");
        if(Boolean.FALSE.equals(r.standingNormally())) facts.put("standing","unable");
        if(r.eatingStatus()!=null) switch(r.eatingStatus().toUpperCase(Locale.ROOT)) {
            case "NORMAL" -> facts.put("feeding","normal");
            case "REDUCED","LESS" -> facts.put("feeding","reduced");
            case "NOT_EATING","NONE" -> facts.put("feeding","refusing");
        }
        if(r.drinkingStatus()!=null) switch(r.drinkingStatus().toUpperCase(Locale.ROOT)) {
            case "NORMAL" -> facts.put("water","normal");
            case "REDUCED","LESS" -> facts.put("water","reduced");
            case "NOT_DRINKING","NONE" -> facts.put("water","refusing");
        }
        List<String> texts=new ArrayList<>();
        texts.add(Objects.toString(r.description(),"")+" "+String.join(" ",Optional.ofNullable(r.symptoms()).orElse(List.of())));
        if(messages!=null) messages.stream().filter(m->"FARMER".equals(m.get("sender")))
            .map(m->Objects.toString(m.get("body"),"")).forEach(texts::add);
        for(String text:texts) {
            // Questions and hypothetical signs are not observations.
            String observed=EmergencyContext.observationText(text).toLowerCase(Locale.ROOT);
            for(Signal signal:SIGNALS) if(has(observed,signal.pattern())) facts.put(signal.field(),signal.value());
        }
        return facts;
    }
    public static Map<String,Object> respond(AssessmentRequest r,String update,List<Map<String,String>> messages,boolean emergency) {
        boolean te="te".equalsIgnoreCase(r.language());String kind=intent(update);
        Map<String,String> facts=facts(r,messages);
        List<String> questions=new ArrayList<>();
        if(!emergency&&!Set.of("GREETING","CAPABILITIES","MEMORY","DEATH_REPORTED","POSSIBLE_DEATH","RECOVERY_REPORTED").contains(kind)) {
            if(questionUnanswered("onset",facts,r)) questions.add(te?"ఇది మొదట ఎప్పుడు గమనించారు?":"When did you first notice the change?");
            else if(questionUnanswered("change",facts,r)) questions.add(te?"పరిస్థితి మారుతోందా?":"Has the condition changed since then?");
        }
        String answer;
        if(kind.equals("GREETING")) {
            answer=te?"నమస్కారం! మీ జంతువులో మీరు గమనించిన మార్పులు చెప్పండి. వాటిని అర్థం చేసుకోవడానికి, పశువైద్యుడికి వివరించడానికి సహాయం చేస్తాను."
                :"Hello! Tell me what you have noticed about your animal. I can help organize observations and identify when veterinary help is needed.";
        } else if(kind.equals("CAPABILITIES")) {
            answer=te?"మీరు తెలిపిన లక్షణాలను క్రమపరచడం, ప్రమాద సూచనలను గుర్తించడం, పశువైద్యుడికి చెప్పాల్సిన వివరాలను సిద్ధం చేయడంలో సహాయపడతాను. నేను నిర్ధారణ లేదా చికిత్స చేయలేను."
                :"I can help you describe changes, flag emergency signs and prepare information for a veterinarian. I cannot diagnose or prescribe.";
        } else if(kind.equals("MEMORY")) {
            String known=explain(facts,new ArrayList<>(facts.keySet()),te);
            answer=known.isBlank()?(te?"ఈ సంభాషణలో ఇంకా నిర్దిష్ట లక్షణాలు నమోదు కాలేదు.":"I don't have specific symptoms recorded in this conversation yet."):known;
        } else if(kind.equals("REASON")) {
            String known=explain(facts,new ArrayList<>(facts.keySet()),te);
            answer=te?known+" కారణం తెలుసుకోవడానికి పశువైద్యుడి పరిశీలన అవసరం. ఒకే లక్షణానికి అనేక కారణాలు ఉండవచ్చు."
                :known+" Several things can lead to these changes. A veterinarian needs to examine the animal to identify the cause.";
        } else if(kind.equals("DEATH_REPORTED")||kind.equals("POSSIBLE_DEATH")) {
            answer=te?"మీ జంతువు గురించి విని చాలా బాధగా ఉంది. మరణాన్ని నిర్ధారించడానికి లేదా తదుపరి చర్యల కోసం పశువైద్యుడిని సంప్రదించండి. ఇతర జంతువులకూ లక్షణాలు ఉంటే తెలియజేయండి."
                :"I'm very sorry. This chat cannot confirm death. Contact a veterinarian immediately to confirm the animal's condition and advise on next steps.";
            questions=List.of();
        } else if(emergency) {
            answer=te?"వెంటనే పశువైద్యుడిని సంప్రదించండి. గుర్తించిన లక్షణాలను, మార్పులను చెప్పండి. ఆమోదించిన సూచనలు ఉంటే మాత్రమే చూడండి."
                :"Call a veterinarian now and describe the reported warning signs and changes. Use published precautions if available; do not wait for this chat.";
            questions=List.of();
        } else if(ConversationEducation.generalIntent(kind)) {
            questions=List.of();
            answer=switch(kind) {
                case "GREETING" -> te?"నమస్కారం! మీ జంతువులో ఏ మార్పు గమనిస్తున్నారు?":"Hello! Tell me what you have noticed about your animal, and I can help you work through the details.";
                case "THANKS" -> te?"మీకు స్వాగతం. ఏదైనా కొత్త మార్పు గమనిస్తే ఇక్కడ చెప్పండి.":"You're welcome. If anything changes, tell me here so we can update the case.";
                default -> te?"నేను జంతువు ఆరోగ్య పరిశీలనలను నమోదు చేసి, సాధారణ సమాచారం అందించి, అత్యవసర లక్షణాలను గుర్తించి పశువైద్యుల పరిచయాలు చూపగలను.":"I can help organize observations, explain relevant general livestock-health information, flag emergency signs and find veterinary contacts. I cannot diagnose or prescribe treatment.";
            };
        } else if(kind.equals("NO_VET")) {
            answer=te?"సమీప ప్రభుత్వ పశువైద్యశాలకు లేదా నమోదిత పశువైద్యుడికి ఫోన్ చేసి ఆన్-కాల్ వైద్యుడు, రిఫరల్, రవాణా వివరాలు అడగండి."
                :"Call a government veterinary hospital or another registered vet for an on-call referral and transport advice. Explain the changes you observed.";
        } else if(kind.equals("ACTION")||kind.equals("CAUSE")) {
            if(Set.of("refusing","reduced").contains(facts.getOrDefault("feeding",""))) {
                answer=te?"మేత తగ్గడం గురించి పశువైద్యుడిని త్వరగా సంప్రదించండి. చివరిసారి ఎప్పుడు తిన్నదో, మేతలో మార్పు ఉందో చెప్పండి. శ్వాస లేదా నిలబడటంలో ఇబ్బంది ఉంటే వెంటనే అత్యవసర సహాయం పొందండి."
                    :"Contact a veterinarian promptly about the feeding change. Tell them when the animal last ate and whether its feed has changed. Seek emergency help immediately if it cannot stand or struggles to breathe.";
            } else if(Set.of("refusing","reduced").contains(facts.getOrDefault("water",""))) {
                answer=te?"నీరు తాగడంలో మార్పును పశువైద్యుడికి వెంటనే తెలియజేయండి. చివరిసారి ఎప్పుడు తాగిందో చెప్పండి."
                    :"Contact a veterinarian promptly about the drinking change. Share when the animal last drank and any other changes you have observed.";
            } else {
                answer=te?"గమనించిన మార్పులు, అవి మొదలైన సమయం పశువైద్యుడికి చెప్పి పరిశీలన కోరండి. తీవ్రమైన లక్షణాలు ఉంటే వెంటనే సహాయం పొందండి."
                    :"Call a veterinarian to discuss the reported changes and when they began. Ask how soon the animal should be examined. Seek emergency help if severe signs develop.";
            }
        } else if(kind.equals("RECOVERY_REPORTED")) {
            answer=te?"మెరుగుదల ఉందని మీరు చెప్పారు. ఈ మార్పును నమోదు చేశాం. లక్షణాలు తిరిగి వస్తే లేదా తీవ్రమైతే పశువైద్యుడిని సంప్రదించండి."
                :"You reported an improvement. I recorded the change; it does not confirm the cause or recovery. Contact your veterinarian if signs return or worsen.";
        } else if(kind.equals("PRECAUTIONS")) {
            answer=te?"పశువైద్యుడి ప్రత్యక్ష సూచన లేకుండా మందులు ఇవ్వవద్దు లేదా శరీరంలో పరికరాలు పెట్టవద్దు."
                :"Do not give medicines or attempt invasive procedures without direct veterinary guidance. Share the observations with your vet.";
        } else if(Set.of("refusing","reduced").contains(facts.getOrDefault("water",""))) {
            answer=te?"నీరు తాగడంలో తగ్గుదల తెలిపారు. చివరిసారి ఎప్పుడు తాగిందో పశువైద్యుడికి చెప్పండి. శ్వాస లేదా నిలబడటంలో ఇబ్బంది ఉంటే వెంటనే సహాయం పొందండి."
                :"You reported reduced drinking. Tell the veterinarian when the animal last drank. If breathing or standing becomes difficult, seek emergency help immediately.";
        } else if(Set.of("refusing","reduced").contains(facts.getOrDefault("feeding",""))) {
            answer=te?"మేత తగ్గినట్లు తెలిపారు"+("normal".equals(facts.get("water"))?", నీరు మామూలుగా తాగుతోంది":"")+". పశువైద్యుడిని త్వరగా సంప్రదించండి. మార్పులు, సమయాన్ని చెప్పండి."
                :"Contact a veterinarian promptly about the reported feeding change. You reported reduced feeding"+("normal".equals(facts.get("water"))?" with normal drinking":"")+". Share its timing and any further changes. If breathing or standing becomes difficult, seek emergency help immediately.";
        } else {
            answer=te?"మీరు తెలిపిన మార్పులను నమోదు చేశాం. కారణం నిర్ధారించడానికి పశువైద్యుడి పరిశీలన అవసరం."
                :"I recorded the changes you described. A veterinarian can assess the cause; share the timing and progression with them.";
        }
        // Tailor the practical next step to the reported change rather than
        // repeat the original symptom or speculate about a diagnosis.
        if(!emergency&&Set.of("ACTION","CAUSE","OBSERVATION").contains(kind)
                &&Set.of("reduced","refusing").contains(facts.getOrDefault("feeding",""))
                &&ConversationEducation.answered("feedChange",r,messages)) {
            answer=te?"మేతలో మార్పు గురించి మీరు వివరించారు. ఈ మార్పు ఎప్పుడు జరిగిందో, తినడం ఎప్పుడు తగ్గిందో నమోదు చేసి పశువైద్యుడికి చెప్పండి. ఆకలి తగ్గడానికి ఒకే కారణం అని భావించవద్దు."
                :"You have provided information about feed changes. Note the timing of that change and when appetite decreased; share both with the veterinarian. Do not assume feed is the only possible cause.";
        }
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("serviceMode","CONTEXT_RULES");result.put("language",te?"te":"en");result.put("conversationIntent",kind);
        result.put("conversationContext",facts);result.put("summary",answer);result.put("followUpQuestions",questions);
        result.put("riskLevel",emergency?"EMERGENCY":Boolean.TRUE.equals(r.gettingWorse())?"HIGH":"MODERATE");
        result.put("vetRecommendation",emergency?"EMERGENCY":"RECOMMENDED");result.put("dataSources",List.of());
        var education=emergency?Map.<String,ConversationEducation.Entry>of():ConversationEducation.matching(r,update,messages);
        if(!education.isEmpty()) {
            var candidates=ConversationEducation.fresh(education,update,messages).values().stream().limit(2).toList();
            ConversationEducation.render(result,answer,candidates,te);
            var specific=ConversationEducation.questions(education).stream()
                .filter(id->questionUnanswered(id,facts,r)&&!ConversationEducation.answered(id,r,messages))
                .map(id->ObservationQuestions.text(id,te)).limit(1).toList();
            if(!specific.isEmpty())result.put("followUpQuestions",specific);
        }
        return result;
    }
    /** Report changes between farmer messages without interpreting them as a diagnosis. */
    public static List<Map<String,String>> changes(List<Map<String,String>> messages) {
        if(messages==null)return List.of();
        Map<String,String> seen=new HashMap<>();List<Map<String,String>> changes=new ArrayList<>();
        for(var message:messages) if("FARMER".equals(message.get("sender"))) {
            var observed=historicalSignals(message.get("body"));
            observed.forEach((field,value)->{
                String previous=seen.put(field,value);
                if(previous!=null&&!previous.equals(value)) changes.add(Map.of("field",field,"from",previous,"to",value));
            });
        }
        return List.copyOf(changes);
    }
    /** Extract only observed, non-diagnostic signs from a previous owned case. */
    public static Map<String,String> historicalSignals(String text) {
        Map<String,String> facts=new LinkedHashMap<>();
        String observed=EmergencyContext.observationText(text).toLowerCase(Locale.ROOT);
        for(Signal signal:SIGNALS) if(has(observed,signal.pattern())) facts.put(signal.field(),signal.value());
        return facts;
    }
    public static String explain(Map<String,String> facts,List<String> focus,boolean te) {
        Map<String,Map<String,String>> en=Map.of(
          "feeding",Map.of("refusing","not eating","reduced","eating less","normal","eating normally"),
          "water",Map.of("refusing","not drinking","reduced","drinking less","normal","drinking normally"),
          "standing",Map.of("unable","unable to stand","normal","standing normally"),"breathing",Map.of("distress","breathing difficulty","normal","breathing normally"),
          "swelling",Map.of("present","swelling"),"temperature",Map.of("fever","reported fever"),
          "timing",Map.of("yesterday","since yesterday","last night","since last night"),
          "course",Map.of("worsening","worsening","improving","improving"));
        Map<String,Map<String,String>> tel=Map.of(
          "feeding",Map.of("refusing","మేత తినకపోవడం","reduced","మేత తగ్గడం","normal","మామూలుగా మేత తినడం"),
          "water",Map.of("refusing","నీరు తాగకపోవడం","reduced","నీరు తక్కువగా తాగడం","normal","మామూలుగా నీరు తాగడం"),
          "standing",Map.of("unable","నిలబడలేకపోవడం","normal","మామూలుగా నిలబడడం"),"breathing",Map.of("distress","శ్వాసలో ఇబ్బంది","normal","మామూలుగా శ్వాస తీసుకోవడం"),
          "swelling",Map.of("present","వాపు"),"temperature",Map.of("fever","తెలిపిన జ్వరం"),
          "timing",Map.of("yesterday","నిన్నటి నుంచి","last night","నిన్న రాత్రి నుంచి"),
          "course",Map.of("worsening","తీవ్రమవడం","improving","మెరుగవడం"));
        List<String> out=new ArrayList<>();var labels=te?tel:en;
        for(String id:focus) if(labels.containsKey(id)&&facts.containsKey(id)) {
            String label=labels.get(id).get(facts.get(id));if(label!=null)out.add(label);
        }
        Map<String,String> extra=te
          ?Map.of("digestive","విరేచనాలు","respiratory","దగ్గు లేదా ముక్కు కారడం","udder","పొదుగు లేదా పాలలో మార్పు",
             "milk","పాలు తగ్గడం","mobility","కుంటడం","skin","చర్మంలో మార్పు","heat","వేడి ప్రభావం")
          :Map.of("digestive","diarrhea","respiratory","cough or nasal discharge","udder","udder or milk changes",
             "milk","reduced milk","mobility","limping","skin","skin changes","heat","heat exposure");
        for(String id:focus) if(extra.containsKey(id)&&facts.containsKey(id))out.add(extra.get(id));
        return out.isEmpty()?"":(te?"మీరు తెలిపిన మార్పులు: ":"Reported changes: ")+String.join(", ",out)+".";
    }
    public static boolean questionUnanswered(String id,Map<String,String> facts,AssessmentRequest r) {
        return switch(id) {
            case "onset" -> !facts.containsKey("timing") && (r.duration()==null||r.duration().equalsIgnoreCase("UNKNOWN"));
            case "change" -> !facts.containsKey("course");
            case "breathing" -> !facts.containsKey("breathing")&&r.breathingNormal()==null;
            case "drinking" -> !facts.containsKey("water")&&r.drinkingStatus()==null;
            case "eating","intakeChange" -> !facts.containsKey("feeding")&&r.eatingStatus()==null;
            case "swellingChange" -> !facts.containsKey("swelling");
            case "temperature" -> r.temperature()==null;
            case "standing" -> !facts.containsKey("standing")&&r.standingNormally()==null;
            case "others" -> r.otherAnimalsAffected()==null;
            default -> true;
        };
    }
}
