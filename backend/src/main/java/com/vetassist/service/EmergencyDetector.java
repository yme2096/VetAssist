package com.vetassist.service;

import com.vetassist.dto.AssessmentRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Fast deterministic screening only. Keep this independent of providers, retrieval, and I/O.
 * These rules flag observations for urgent veterinary review; they do not diagnose.
 */
@Component
public class EmergencyDetector {
    public record Trigger(String key, String english, String telugu) {
        public String label(String language) {
            return "te".equalsIgnoreCase(language) ? telugu : english;
        }
    }

    private static final List<TriggerRule> RULES = List.of(
            rule("BREATHING", "Breathing difficulty or abnormal breathing", "శ్వాసలో ఇబ్బంది లేదా అసాధారణ శ్వాస",
                    "difficulty breathing", "breathing difficulty", "shortness of breath", "respiratory distress",
                    "శ్వాస ఇబ్బంది", "శ్వాస తీసుకోవడం కష్టం", "ఊపిరి ఆడకపోవడం",
                    "breathing trouble", "trouble breathing", "struggling to breathe",
                    "struggles to breathe", "cannot breathe", "can't breathe",
                    "unable to breathe", "gasping", "labored breathing",
                    "laboured breathing", "mouth breathing", "శ్వాసలో ఇబ్బంది",
                    "శ్వాస తీసుకోవడంలో ఇబ్బంది", "శ్వాస తీసుకోలేక", "ఊపిరి తీసుకోలేక",
                    "ఊపిరి ఆడటం లేదు", "ఊపిరి ఆడడం లేదు", "ఊపిరి తీసుకోవడం కష్ట",
                    "శ్వాస తీసుకోవడం కష్ట"),
            rule("STANDING", "Unable to stand normally", "సాధారణంగా నిలబడలేకపోవడం",
                    "inability to stand", "unable to stand", "cannot stand", "నిలబడలేక", "నిలబడలేకపో",
                    "can't stand", "cannot get up", "can't get up",
                    "లేవలేక", "నిలబడటం లేదు"),
            rule("COLLAPSE", "Collapse or loss of consciousness", "కుప్పకూలడం లేదా స్పృహ కోల్పోవడం",
                    "collapse", "collapsed", "unconscious", "unresponsive", "కుప్పకూల", "స్పృహ కోల్పో"),
            rule("BLEEDING", "Severe or uncontrolled bleeding", "తీవ్రమైన లేదా ఆగని రక్తస్రావం",
                    "severe bleeding", "uncontrolled bleeding", "తీవ్ర రక్తస్రావ", "ఆగని రక్తస్రావ"),
            rule("SEIZURE", "Seizure or convulsion", "మూర్ఛ లేదా ఫిట్స్",
                    "seizure", "convulsion", "fits", "మూర్ఛ", "ఫిట్స్"),
            rule("POISONING", "Possible poisoning or toxin exposure", "విషం లేదా హానికర పదార్థం తిన్న అనుమానం",
                    "poison", "toxin", "chemical ingestion", "విషం", "విష పదార్థ", "రసాయనం తాగ"),
            rule("BLOAT", "Abdominal swelling or suspected bloat", "పొట్ట ఉబ్బరం అనుమానం",
                    "severe abdominal swelling", "bloat", "distended abdomen", "తీవ్రమైన పొట్ట ఉబ్బర", "పొట్ట ఉబ్బర",
                    "abdominal swelling", "swollen abdomen", "swollen belly",
                    "swollen stomach", "distended belly", "distended stomach",
                    "abdomen is swollen", "stomach is swollen", "belly is swollen",
                    "left flank is swollen", "swollen left flank", "swelling of the left flank",
                    "left side is swollen", "left side is bulging", "ruminal tympany",
                    "పొట్ట ఉబ్బ", "కడుపు ఉబ్బ", "కడుపు బాగా ఉబ్బ",
                    "పొట్ట బాగా ఉబ్బ", "పొట్ట బాగా వాచ", "కడుపు వాచ",
                    "పొట్ట వాచ", "ఎడమ వైపు ఉబ్బ", "ఎడమవైపు ఉబ్బ"),
            rule("INJURY", "Severe injury or trauma", "తీవ్రమైన గాయం",
                    "severe injury", "major trauma", "serious injury", "తీవ్రమైన గాయం", "పెద్ద గాయం"),
            rule("WEAKNESS", "Extreme weakness", "తీవ్రమైన నీరసం",
                    "extreme weakness", "profound weakness", "తీవ్ర నీరసం", "చాలా నీరస"),
            rule("ABNORMAL_BEHAVIOR", "Sudden abnormal behavior or severe distress", "ఆకస్మిక అసాధారణ ప్రవర్తన లేదా తీవ్రమైన ఇబ్బంది",
                    "abnormal behavior", "sudden behavior change", "severe distress", "ఆకస్మిక అసాధారణ ప్రవర్తన"),
            rule("OUTBREAK", "Similar severe signs in multiple animals", "అనేక జంతువుల్లో ఒకే తీవ్రమైన లక్షణాలు",
                    "contagious outbreak", "several animals", "multiple animals", "many animals sick",
                    "అనేక జంతువులు", "చాలా జంతువులకు"),
            rule("SUDDEN_DEATH", "Sudden animal death reported", "ఆకస్మిక జంతు మరణం నివేదించబడింది",
                    "sudden death", "died suddenly", "ఆకస్మిక మరణ", "అకస్మాత్తుగా చన")
    );

    public List<Trigger> triggeredObservations(AssessmentRequest request) {
        String observed = (String.join(" ", Optional.ofNullable(request.symptoms()).orElse(List.of()))
                + " " + Optional.ofNullable(request.description()).orElse(""))
                .toLowerCase(Locale.ROOT).replace("’", "'").replaceAll("\\s+", " ");
        List<Trigger> matches = new ArrayList<>();
        if (Boolean.FALSE.equals(request.breathingNormal()) || RULES.get(0).matches(observed)) {
            matches.add(RULES.get(0).trigger());
        }
        if (Boolean.FALSE.equals(request.standingNormally()) || RULES.get(1).matches(observed)) {
            matches.add(RULES.get(1).trigger());
        }
        for (int i = 2; i < RULES.size(); i++) {
            TriggerRule rule=RULES.get(i);
            boolean separatedBloat=rule.trigger().key().equals("BLOAT")
                    && observed.matches("(?s).*(పొట్ట|కడుపు).{0,50}(ఉబ్బ|వాచ|వాపు).*");
            if (rule.matches(observed) || separatedBloat) matches.add(rule.trigger());
        }
        return List.copyOf(matches);
    }


    // Keep earlier warning signs when a long conversation exceeds the bounded assessment description.
    public List<Trigger> caseTriggers(AssessmentRequest request, java.util.Map<String,Object> prior) {
        List<Trigger> found = new ArrayList<>(triggeredObservations(request));
        if ("EMERGENCY_RULES".equals(prior.get("serviceMode")) && prior.get("triggeredObservations") instanceof List<?> labels) {
            for (TriggerRule rule : RULES) {
                Trigger t = rule.trigger();
                boolean legacyBloat=t.key().equals("BLOAT") && (labels.contains("Severe abdominal swelling or bloat")
                        || labels.contains("తీవ్రమైన పొట్ట ఉబ్బరం"));
                if (!found.contains(t) && (labels.contains(t.english()) || labels.contains(t.telugu()) || legacyBloat)) found.add(t);
            }
        }
        return List.copyOf(found);
    }

    public boolean isEmergency(AssessmentRequest request) {
        return !triggeredObservations(request).isEmpty();
    }

    private static TriggerRule rule(String key, String english, String telugu, String... terms) {
        return new TriggerRule(new Trigger(key, english, telugu), terms);
    }

    private record TriggerRule(Trigger trigger, List<String> terms) {
        private TriggerRule(Trigger trigger, String... terms) {
            this(trigger, List.of(terms));
        }

        boolean matches(String observed) {
            for (String term : terms) {
                if (observed.contains(term.toLowerCase(Locale.ROOT))) return true;
            }
            return false;
        }
    }
}
