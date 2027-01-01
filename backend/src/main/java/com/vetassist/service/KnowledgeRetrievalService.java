package com.vetassist.service;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.entity.VeterinaryKnowledgeChunk;
import com.vetassist.entity.VeterinaryKnowledgeSource;
import com.vetassist.repository.VeterinaryKnowledgeChunkRepository;
import com.vetassist.repository.VeterinaryKnowledgeSourceRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class KnowledgeRetrievalService {
    private final VeterinaryKnowledgeSourceRepository repo;
    private final VeterinaryKnowledgeChunkRepository chunks;
    private final KnowledgeEmbeddingService embeddings;

    public KnowledgeRetrievalService(VeterinaryKnowledgeSourceRepository repo,
            VeterinaryKnowledgeChunkRepository chunks, KnowledgeEmbeddingService embeddings) {
        this.repo = repo; this.chunks = chunks; this.embeddings = embeddings;
    }

    public List<Map<String,String>> retrieve(AssessmentRequest request) {
        String query = String.join(" ", Optional.ofNullable(request.symptoms()).orElse(List.of())) + " "
                + Optional.ofNullable(request.description()).orElse("");
        // Canonical observed signs bridge Telugu and informal descriptions to English source tags.
        var signals=com.vetassist.ai.ConversationEngine.historicalSignals(query);
        Map<String,String> vocabulary=Map.of("feeding","appetite feeding","water","drinking hydration",
            "standing","recumbency standing","breathing","respiratory breathing",
            "swelling","bloat tympany abdominal distension","temperature","fever temperature");
        for(String field:signals.keySet()) if(vocabulary.containsKey(field)) query+=" "+vocabulary.get(field);
        Set<String> queryTerms = terms(query);
        List<VeterinaryKnowledgeSource> approved = approvedFor(request);
        if (approved.isEmpty()) return List.of();
        var queryVector = embeddings.embed(query);
        if (queryVector.isPresent()) {
            var semantic = chunks.findAllBySource_StatusAndEmbeddingJsonIsNotNull("APPROVED").stream()
                    .filter(c -> approved.stream().anyMatch(s -> s.id.equals(c.source.id)))
                    .map(c -> Map.entry(c, KnowledgeEmbeddingService.cosine(queryVector.get(), embeddings.decode(c.embeddingJson))))
                    .filter(e -> e.getValue() >= 0.20)
                    .sorted(Map.Entry.<VeterinaryKnowledgeChunk,Double>comparingByValue().reversed())
                    .limit(3).map(e -> sourceMap(e.getKey().source, e.getKey().content)).toList();
            if (!semantic.isEmpty()) return semantic;
        }
        return approved.stream().map(s -> Map.entry(s, score(s, queryTerms)))
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<VeterinaryKnowledgeSource,Integer>comparingByValue().reversed())
                .limit(3).map(e -> sourceMap(e.getKey(),e.getKey().content)).toList();
    }

    /** Extract only explicitly sectioned precautions from approved and species-matched sources. */
    public Map<String,Object> retrieveEmergencyPrecautions(AssessmentRequest request) {
        Set<String> topics = new HashSet<>();
        for (var trigger : new EmergencyDetector().triggeredObservations(request)) {
            topics.add(trigger.key().toLowerCase(Locale.ROOT));
            if (trigger.key().equals("BLOAT")) topics.addAll(Set.of("tympany","bloating"));
        }
        List<String> precautions = new ArrayList<>();
        List<Map<String,String>> sources = new ArrayList<>();
        for (VeterinaryKnowledgeSource source : approvedFor(request)) {
            // A shared word in a document body is not evidence that its instructions apply to this emergency.
            if (source.species == null || !source.species.equalsIgnoreCase(request.animalType())
                    || source.withdrawnAt != null || source.reviewedAt == null || source.reviewedBy == null
                    || source.reviewedBy.professionalLicense == null || source.reviewedBy.professionalLicense.isBlank()
                    || source.sourceUrl == null || source.sourceUrl.isBlank()
                    || Collections.disjoint(terms(Objects.toString(source.topicTags,"")),topics)) continue;
            List<String> extracted = extractPrecautions(source.content);
            if (extracted.isEmpty()) continue;
            precautions.addAll(extracted);
            sources.add(Map.of("title", source.title + " (reviewed " + source.reviewedAt + ")", "sourceUrl", source.sourceUrl));
        }
        return Map.of("precautions", precautions.stream().distinct().limit(8).toList(), "sources", sources.stream().distinct().toList());
    }

    private List<String> extractPrecautions(String content) {
        List<String> result = new ArrayList<>();
        boolean section = false;
        boolean sawBullet = false;
        for (String line : content.split("\\R")) {
            String clean = line.trim();
            String lower = clean.toLowerCase(Locale.ROOT);
            if (lower.matches("#{0,6}\\s*(veterinarian[- ]reviewed precautions|emergency precautions|precautions approved by veterinarian)\\s*:?") ) { section = true; continue; }
            if (section && clean.isBlank()) { if (sawBullet) break; else continue; }
            if (section && lower.matches("#{1,6}\\s+.*")) break;
            if (!section) continue;
            String bullet = clean.replaceFirst("^(?:[-*•]|\\d+[.)])\\s*", "");
            if (bullet.equals(clean) || bullet.isBlank() || bullet.length() > 300 || unsafeInstruction(bullet)) continue;
            result.add(bullet);
            sawBullet = true;
        }
        return result;
    }

    private boolean unsafeInstruction(String line) {
        String x = line.toLowerCase(Locale.ROOT);
        return Pattern.compile("\\b(mg|mcg|ml|cc|dose|dosage|tablet|injection|antibiotic|medicine|medication|prescribe|treatment)\\b").matcher(x).find()
                || Pattern.compile("\\b\\d+(?:\\.\\d+)?\\s*(?:g|mg|mcg|ml|cc|tablet|dose)\\b").matcher(x).find()
                || List.of("మందు", "ఔషధ", "మోతాదు", "ఇంజెక్షన్", "యాంటీబయాటిక్", "చికిత్స").stream().anyMatch(x::contains);
    }

    private List<VeterinaryKnowledgeSource> approvedFor(AssessmentRequest request) {
        return repo.findAllByStatusOrderBySubmittedAtDesc("APPROVED").stream()
                .filter(s -> "APPROVED".equals(s.status) && s.withdrawnAt == null
                    && s.reviewedAt != null && s.reviewedBy != null
                    && s.reviewedBy.professionalLicense != null && !s.reviewedBy.professionalLicense.isBlank()
                    && s.sourceUrl != null && s.sourceUrl.startsWith("https://"))
                .filter(s -> s.species == null || s.species.isBlank() || s.species.equalsIgnoreCase(request.animalType()))
                .toList();
    }
    private Map<String,String> sourceMap(VeterinaryKnowledgeSource source, String content) {
        Map<String,String> item = new LinkedHashMap<>(); item.put("title", source.title);
        item.put("sourceUrl", Optional.ofNullable(source.sourceUrl).orElse(""));
        item.put("excerpt", content.substring(0, Math.min(900, content.length()))); return item;
    }
    private int score(VeterinaryKnowledgeSource source, Set<String> query) {
        Set<String> document = terms(source.title + " " + source.topicTags + " " + source.content);
        return (int) query.stream().filter(document::contains).count();
    }
    private Set<String> terms(String text) {
        return Pattern.compile("[\\p{L}]{3,}").matcher(text.toLowerCase(Locale.ROOT)).results()
                .map(MatchResult::group).filter(w -> !Set.of("and","the","for","with","from","what","when","how","other","animal","have","been","this","that","are").contains(w))
                .collect(Collectors.toSet());
    }
}
