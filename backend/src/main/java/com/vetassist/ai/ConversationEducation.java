package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.*;
import java.util.regex.Pattern;

/**
 * General veterinary education, NOT approved clinical protocols or personalized
 * treatment. Every sentence is pinned to a public reference. The provider can
 * select and order eligible sentences, never generate a clinical claim.
 */
final class ConversationEducation {
    private ConversationEducation() {}
    record Entry(String id,String title,String url,String en,String te,String question) {
        String text(boolean telugu) {return telugu?te:en;}
        Map<String,String> source(){return Map.of("title",title,"sourceUrl",url);}
    }
    private static final Entry FEED = new Entry("diet","MSD Veterinary Manual — Simple Indigestion in Ruminants",
        "https://www.msdvetmanual.com/digestive-system/diseases-of-the-ruminant-forestomach/simple-indigestion-in-ruminants",
        "A sudden change in feed quality or amount can upset digestion and reduce appetite in cattle.",
        "మేత నాణ్యత లేదా పరిమాణంలో అకస్మాత్తుగా మార్పు వల్ల పశువుల్లో జీర్ణక్రియ దెబ్బతిని ఆకలి తగ్గవచ్చు.","feedChange");
    private static final Entry APPETITE = new Entry("appetite","MSD Veterinary Manual — Disease Screening in Beef Cattle",
        "https://www.msdvetmanual.com/management-and-nutrition/preventative-health-care-and-husbandry-of-beef-cattle/disease-screening-treatment-and-surveillance-in-beef-cattle",
        "Lack of appetite is one of the signs used when screening cattle for illness. An examination can help establish what is happening.",
        "పశువుల ఆరోగ్యం పరిశీలించేటప్పుడు ఆకలి లేకపోవడాన్ని ఒక లక్షణంగా చూస్తారు. కారణం తెలుసుకోవడానికి పశువైద్య పరీక్ష అవసరం.","feedChange");
    private static final Entry HEAT = new Entry("heat","University of Minnesota Extension — Heat Stress in Dairy Cattle",
        "https://extension.umn.edu/agriculture/animals-and-livestock/dairy/heat-stress-in-dairy-cattle",
        "Hot, humid conditions can reduce feed intake and milk production in dairy cattle.",
        "వేడి, తేమ ఎక్కువగా ఉన్న వాతావరణంలో పాడి పశువులు మేత తక్కువగా తీసుకోవచ్చు, పాల ఉత్పత్తి తగ్గవచ్చు.","heatExposure");
    private static final Entry UDDER = new Entry("udder","MSD Veterinary Manual — Mastitis in Cattle",
        "https://www.msdvetmanual.com/reproductive-system/mastitis-in-large-animals/mastitis-in-cattle",
        "Abnormal milk or a swollen, painful udder can occur with mastitis, an inflammation of the mammary gland.",
        "పాలలో అసాధారణ మార్పులు లేదా పొదుగులో వాపు, నొప్పి మాస్టిటిస్ అనే పాల గ్రంథి వాపులో కనిపించవచ్చు.","udderSigns");
    private static final Entry CALF = new Entry("calfStool","MSD Veterinary Manual — Diarrhea in Neonatal Ruminants",
        "https://www.msdvetmanual.com/digestive-system/intestinal-diseases-in-ruminants/diarrhea-in-neonatal-ruminants",
        "Diarrhea in young calves has several possible causes; fluid loss and dehydration can become serious.",
        "చిన్న దూడల్లో విరేచనాలకు అనేక కారణాలు ఉన్నాయి; శరీరంలో ద్రవాలు తగ్గడం తీవ్రమవచ్చు.","stoolChange");
    private static final Entry RESP = new Entry("respiratory","MSD Veterinary Manual — Bovine Respiratory Disease Complex",
        "https://www.msdvetmanual.com/respiratory-system/bovine-respiratory-disease-complex/overview-of-bovine-respiratory-disease-complex",
        "Cough can occur with bovine respiratory illnesses; fever may also be present. A cough alone cannot identify the cause.",
        "పశువుల శ్వాసకోశ వ్యాధుల్లో దగ్గు కనిపించవచ్చు. కొన్నిసార్లు జ్వరం కూడా ఉండవచ్చు. దగ్గుతో మాత్రమే కారణాన్ని నిర్ధారించలేం.","coughDetails");

    private static final Entry LAME = new Entry("lameness","MSD Veterinary Manual — Overview of Lameness in Cattle",
        "https://www.msdvetmanual.com/musculoskeletal-system/lameness-in-cattle/overview-of-lameness-in-cattle",
        "Lameness is a sign rather than a single disease. Problems can originate in the hoof or elsewhere in the limb.",
        "కుంటడం ఒక లక్షణం మాత్రమే. సమస్య గిట్టలో లేదా కాలి ఇతర భాగాల్లో ఉండవచ్చు.","movementChange");
    private static final Entry SKIN = new Entry("skin","MSD Veterinary Manual — Dermatophytosis in Cattle",
        "https://www.msdvetmanual.com/integumentary-system/dermatophytosis/dermatophytosis-in-cattle",
        "Crusty, scaly patches with hair loss can occur with ringworm in cattle. Similar skin changes need veterinary assessment.",
        "పశువుల్లో రింగ్‌వార్మ్ వల్ల పొలుసులు, పొరలు, వెంట్రుకలు రాలే మచ్చలు కనిపించవచ్చు. ఇలాంటి చర్మ మార్పులను పశువైద్యుడు పరిశీలించాలి.","skinChange");
    static boolean generalIntent(String kind) {
        return Set.of("GREETING","CAPABILITIES","THANKS").contains(kind);
    }
    static boolean eligibleIntent(String kind) {
        return !generalIntent(kind)&&!Set.of("DEATH_REPORTED","POSSIBLE_DEATH","RECOVERY_REPORTED","NO_VET","PRECAUTIONS").contains(kind);
    }
    private static boolean has(String text,String pattern){return Pattern.compile(pattern,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(text).find();}
    static Map<String,Entry> matching(AssessmentRequest r,String update,List<Map<String,String>> messages) {
        Map<String,Entry> matched=new LinkedHashMap<>();
        String kind=ConversationEngine.intent(update);
        if(!eligibleIntent(kind))return matched;
        String species=Objects.toString(r.animalType(),"").toLowerCase(Locale.ROOT);
        boolean cow=species.equals("cow"), calf=species.equals("calf");
        // These references are cattle-specific; never generalize them to other species.
        if(!cow&&!calf)return matched;
        Map<String,String> facts=ConversationEngine.facts(r,messages);
        String context=Objects.toString(r.description(),"")+" "+Objects.toString(update,"");
        boolean feeding=Set.of("reduced","refusing").contains(facts.getOrDefault("feeding",""));
        boolean milk=has(context,"\\b(?:mastitis|udder|abnormal milk|clots in milk|milk (?:has|contains) clots)\\b|పొదుగు|మాస్టిటిస్|పాలలో గడ్డ");
        boolean outdoorHeat=has(context,"\\b(?:hot weather|heat stress|high humidity|very hot|hot outside|heat wave)\\b|ఎండ|వేడి వాతావరణం");
        // Put the question's explicitly mentioned topic first.
        if(cow&&milk)matched.put(UDDER.id(),UDDER);
        if(calf&&has(context,"\\b(?:diarrh\\w*|scours|watery stool|loose stool)\\b|విరేచన"))matched.put(CALF.id(),CALF);
        if(has(context,"\\b(?:cough\\w*|respiratory illness)\\b|దగ్గు"))matched.put(RESP.id(),RESP);
        if(cow&&has(context,"\\b(?:limp\\w*|lame|lameness)\\b|కుంటుత|కుంటుతోంది"))matched.put(LAME.id(),LAME);
        if((cow||calf)&&has(context,"\\b(?:hair loss|scaly patches|crusty patches|ringworm)\\b|జుట్టు రాల|చర్మం మీద మచ్చ"))matched.put(SKIN.id(),SKIN);
        if(cow&&outdoorHeat)matched.put(HEAT.id(),HEAT);
        if(cow&&(feeding||has(update,"\\b(?:reduced appetite|not eating|eating less|feed change|loss of appetite)\\b|ఆకలి తగ్గ|మేత తినడం లేదు"))) {
            if(has(context,"\\b(?:changed (?:the |its )?feed|new feed|change in feed|feed change|different feed)\\b|మేత మారింది"))
                matched.put(FEED.id(),FEED);
            else matched.put(APPETITE.id(),APPETITE);
        }
        return matched;
    }
    /** Avoid repeating an educational paragraph on every update, but keep it
     * available when the farmer explicitly asks for an explanation again. */
    static Map<String,Entry> fresh(Map<String,Entry> matches,String update,List<Map<String,String>> messages) {
        String kind=ConversationEngine.intent(update);
        if(messages==null||Set.of("CAUSE","REASON","QUESTION").contains(kind))return matches;
        Map<String,Entry> fresh=new LinkedHashMap<>(matches);
        for(var message:messages) if("ASSISTANT".equals(message.get("sender"))) {
            String body=Objects.toString(message.get("body"),"");
            fresh.entrySet().removeIf(e->body.contains(e.getValue().en())||body.contains(e.getValue().te()));
        }
        return fresh;
    }
    static void render(Map<String,Object> result,String base,List<Entry> entries,boolean te) {
        result.put("summary",base);
        result.put("educationSources",List.of());
        if(entries.isEmpty())return;
        String explanation=String.join(" ",entries.stream().map(e->e.text(te)).toList());
        result.put("summary",base+"\n\n"+(te?"సాధారణ సమాచారం: ":"General information: ")+explanation+
            (te?" ఇది మీ జంతువుకు నిర్ధారణ కాదు.":" This does not establish the cause in your animal."));
        result.put("educationSources",entries.stream().map(Entry::source).distinct().toList());
    }
    static Set<String> questions(Map<String,Entry> matching) {
        Set<String> out=new LinkedHashSet<>();matching.values().forEach(e->out.add(e.question()));return out;
    }
    static boolean answered(String id,AssessmentRequest r,List<Map<String,String>> messages) {
        String text=Objects.toString(r.description(),"");
        if(messages!=null)text+=" "+String.join(" ",messages.stream().filter(m->"FARMER".equals(m.get("sender"))).map(m->Objects.toString(m.get("body"),"")).toList());
        return switch(id) {
            case "feedChange" -> has(text,"\\b(?:no (?:change in|new) feed|changed (?:the |its )?feed|new feed|same feed|different feed|feed (?:changed|unchanged))\\b|మేత మార్చ|మేత మారలేదు");
            case "heatExposure" -> has(text,"\\b(?:hot weather|heat stress|high humidity|very hot|hot outside|cool weather)\\b|ఎండ|వేడి వాతావరణం");
            case "udderSigns" -> has(text,"\\b(?:swollen udder|udder (?:is )?(?:swollen|painful)|clots in milk|normal milk|no swelling)\\b|పొదుగు వాపు|పాలలో గడ్డ");
            case "skinChange" -> has(text,"\\b(?:hair loss|scaly|crusty|ringworm|patches)\\b|జుట్టు రాల|మచ్చ");
            case "coughDetails" -> has(text,"\\b(?:dry cough|wet cough|coughing since|cough since|no cough)\\b|దగ్గు నిన్న");
            default -> false;
        };
    }
}
