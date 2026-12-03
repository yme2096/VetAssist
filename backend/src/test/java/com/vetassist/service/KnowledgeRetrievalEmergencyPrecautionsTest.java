package com.vetassist.service;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.entity.VeterinaryKnowledgeSource;
import com.vetassist.repository.VeterinaryKnowledgeChunkRepository;
import com.vetassist.repository.VeterinaryKnowledgeSourceRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KnowledgeRetrievalEmergencyPrecautionsTest {
    @Test void onlyExplicitSafePrecautionsFromApprovedMatchingSpeciesAreReturned() {
        VeterinaryKnowledgeSourceRepository sources = mock(VeterinaryKnowledgeSourceRepository.class);
        VeterinaryKnowledgeChunkRepository chunks = mock(VeterinaryKnowledgeChunkRepository.class);
        KnowledgeEmbeddingService embeddings = mock(KnowledgeEmbeddingService.class);
        when(sources.findAllByStatusOrderBySubmittedAtDesc("APPROVED")).thenReturn(List.of(
                source("Cow emergency breathing", "APPROVED", "Emergency breathing", "# Veterinarian-reviewed precautions:\n- Keep the animal calm and minimize handling.\n- Give 10 ml medicine now.\n- Move the animal away from smoke."),
                source("Goat breathing", "APPROVED", "breathing", "# Veterinarian-reviewed precautions:\n- Keep away from smoke."),
                source("Cow feeding", "APPROVED", "feeding", "# Veterinarian-reviewed precautions:\n- Offer usual feed."),
                source("Cow notes", "PENDING", "breathing", "# Veterinarian-reviewed precautions:\n- Keep calm.")));
        when(embeddings.embed(anyString())).thenReturn(Optional.empty());
        KnowledgeRetrievalService service = new KnowledgeRetrievalService(sources, chunks, embeddings);
        AssessmentRequest request = new AssessmentRequest("Cow", null, null, null, null,
                List.of("Difficulty breathing"), "", "LESS_THAN_6_HOURS", "NORMAL", "NORMAL",
                true, false, null, false, false, "en");

        Map<String,Object> result = service.retrieveEmergencyPrecautions(request);
        assertEquals(List.of("Keep the animal calm and minimize handling.", "Move the animal away from smoke."), result.get("precautions"));
        assertEquals(1, ((List<?>)result.get("sources")).size());
    }

    private VeterinaryKnowledgeSource source(String title, String status, String topic, String content) {
        VeterinaryKnowledgeSource source = new VeterinaryKnowledgeSource(); source.title=title;
        source.status=status; source.species=title.startsWith("Goat")?"Goat":"Cow"; source.topicTags=topic; source.content=content;
        source.sourceUrl="https://example.test/source"; return source;
    }
}
