package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.service.EmergencyDetector;
import java.util.*;
import java.util.regex.Pattern;

/** Reported observations and coordination only. Never diagnoses or recommends treatment. */
public final class EmergencyContext {
    private EmergencyContext() {}
    private static final Pattern FEVER=Pattern.compile("\\b(fever|feverish|high temperature)\\b|జ్వరం|జ్వరము",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    public static boolean feverMentioned(String text) {
        if(text==null) return false;
        String s=text.toLowerCase(Locale.ROOT);
        if(s.matches("(?s).*\\b(no|without|not a)\\s+fever\\b.*") || s.contains("జ్వరం లేదు")) return false;
        return FEVER.matcher(s).find();
    }
    public static List<String> additionalObservations(AssessmentRequest r,List<EmergencyDetector.Trigger> triggers) {
        boolean te="te".equalsIgnoreCase(r.language());
        if(!triggers.stream().anyMatch(t->t.key().equals("BLOAT")) || !feverMentioned(
                Objects.toString(r.description(),"")+" "+String.join(" ",Optional.ofNullable(r.symptoms()).orElse(List.of())))) return List.of();
        return List.of(te
          ? "పొట్ట వాపుతో పాటు జ్వరం కూడా తెలిపినట్లు ఉంది. కారణం నిర్ధారించడానికి పశువైద్య పరిశీలన అవసరం."
          : "Fever was also reported with the swelling. The cause needs veterinary assessment; do not assume uncomplicated bloat.");
    }
    public static String followUp(AssessmentRequest r,String update,List<EmergencyDetector.Trigger> triggers) {
        boolean te="te".equalsIgnoreCase(r.language());
        String text=Objects.toString(update,"").trim();
        String quoted=text.length()>200?text.substring(0,200)+"…":text;
        String base=te?"మీ కొత్త వివరాలు నమోదు చేశాం — “"+quoted+"”. ":"Your update was recorded — “"+quoted+"”. ";
        if(!additionalObservations(r,triggers).isEmpty()) base+=te
            ?"పొట్ట వాపుతో పాటు జ్వరం ఉందని పశువైద్యుడికి చెప్పండి. "
            :"Tell the veterinarian about the reported fever as well as the swelling. ";
        return base+(te?"దగ్గరలో వైద్యుడు లేకపోతే ప్రభుత్వ పశువైద్యశాలకు లేదా మరో నమోదిత పశువైద్యుడికి వెంటనే ఫోన్ చేసి రిఫరల్ అడగండి. చాట్ కోసం వేచి ఉండవద్దు."
                :"If no vet is nearby, call a government veterinary hospital or another registered vet for urgent phone guidance and a referral. Do not wait on this chat.");
    }
}
