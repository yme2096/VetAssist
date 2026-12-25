package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.dto.AssessmentRequest;
import org.springframework.stereotype.Component;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Pattern;

/** Deterministic, offline screening. It flags reported signs without diagnosing their cause. */
@Component
public class EmergencyDetector {
    public record Trigger(String key, String english, String telugu) {
        public String label(String language) { return "te".equalsIgnoreCase(language) ? telugu : english; }
    }
    private record RuleData(String key,String en,String te,List<String> terms,List<String> patterns) {}
    private record Spec(List<RuleData> rules,String negationBefore,String negationAfter,
                        String historicBefore,String resolvedAfter,String pastTime) {}
    private record Rule(Trigger trigger,List<Pattern> patterns) {}
    private static final int FLAGS=Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    private static final Spec SPEC=load();
    private static final List<Rule> RULES=SPEC.rules().stream().map(r -> {
        List<Pattern> patterns=new ArrayList<>();
        for(String term:r.terms()) {
            String t=term.toLowerCase(Locale.ROOT);
            String before=asciiWord(t.charAt(0))?"(?<![a-z0-9])":"";
            String after=asciiWord(t.charAt(t.length()-1))?"(?![a-z0-9])":"";
            patterns.add(Pattern.compile(before+Pattern.quote(t)+after,FLAGS));
        }
        r.patterns().forEach(p->patterns.add(Pattern.compile(p,FLAGS)));
        return new Rule(new Trigger(r.key(),r.en(),r.te()),List.copyOf(patterns));
    }).toList();
    private static final Pattern BEFORE=Pattern.compile(SPEC.negationBefore(),FLAGS);
    private static final Pattern AFTER=Pattern.compile(SPEC.negationAfter(),FLAGS);
    private static final Pattern HISTORIC=Pattern.compile(SPEC.historicBefore(),FLAGS);
    private static final Pattern RESOLVED=Pattern.compile(SPEC.resolvedAfter(),FLAGS);
    private static final Pattern PAST=Pattern.compile(SPEC.pastTime(),FLAGS);
    private static Spec load() {
        try(InputStream in=EmergencyDetector.class.getResourceAsStream("/emergency-rules.json")) {
            if(in==null)throw new IllegalStateException("Missing emergency screening rules");
            return new ObjectMapper().readValue(in,Spec.class);
        }catch(Exception ex){throw new ExceptionInInitializerError(ex);}
    }
    private static boolean asciiWord(char c){return c>='a'&&c<='z'||c>='0'&&c<='9';}
    private static String normalize(String s){
        return Objects.toString(s,"").toLowerCase(Locale.ROOT)
                .replaceAll("\\b(?:takign|takng|taikng)\\b","taking")
                .replaceAll("\\b(?:breathign|breathng|breating|brething|breathin)\\b","breathing").replace('’','\'')
                .replace('\n',';').replace('\r',';').replaceAll("\\s+"," ");
    }
    private static boolean matches(Rule rule,String text) {
        String[] clauses=text.split("(?<=[.!?;,])|\\b(?:but|however)\\b");
        for(String clause:clauses) for(Pattern pattern:rule.patterns()) {
            var match=pattern.matcher(clause);
            while(match.find()) {
                String prefix=clause.substring(0,match.start());
                String suffix=clause.substring(match.end());
                if(BEFORE.matcher(prefix).find() || AFTER.matcher(suffix).find())continue;
                // A past event is excluded only with explicit distant history or recovery.
                String throughMatch=prefix+match.group();
                boolean past=HISTORIC.matcher(throughMatch).find() && List.of("since","still","now","currently").stream().noneMatch(clause::contains);
                boolean historical=past && PAST.matcher(clause).find();
                boolean resolved=past && RESOLVED.matcher(text.substring(text.indexOf(clause)+clause.length())).find();
                if(historical || resolved)continue;
                return true;
            }
        }
        return false;
    }
    public List<Trigger> triggeredObservations(AssessmentRequest request) {
        String observed=normalize(String.join(";",Optional.ofNullable(request.symptoms()).orElse(List.of()))
                +";"+Objects.toString(request.description(),""));
        List<Trigger> found=new ArrayList<>();
        for(Rule rule:RULES) {
            boolean structured=rule.trigger().key().equals("BREATHING")&&Boolean.FALSE.equals(request.breathingNormal())
                    ||rule.trigger().key().equals("STANDING")&&Boolean.FALSE.equals(request.standingNormally());
            if(structured || matches(rule,observed))found.add(rule.trigger());
        }
        return List.copyOf(found);
    }
    // Preserve prior emergency signs across bounded conversation descriptions.
    public List<Trigger> caseTriggers(AssessmentRequest request,Map<String,Object> prior) {
        List<Trigger> found=new ArrayList<>(triggeredObservations(request));
        if("EMERGENCY_RULES".equals(prior.get("serviceMode")) && prior.get("triggeredObservations") instanceof List<?> labels) {
            for(Rule rule:RULES) {
                Trigger t=rule.trigger();
                boolean legacy=t.key().equals("BLOAT")&&(labels.contains("Severe abdominal swelling or bloat")||labels.contains("తీవ్రమైన పొట్ట ఉబ్బరం"));
                if(!found.contains(t)&&(labels.contains(t.english())||labels.contains(t.telugu())||legacy))found.add(t);
            }
        }
        return List.copyOf(found);
    }
    public boolean isEmergency(AssessmentRequest request){return !triggeredObservations(request).isEmpty();}
}
