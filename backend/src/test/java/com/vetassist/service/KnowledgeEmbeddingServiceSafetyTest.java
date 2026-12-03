package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class KnowledgeEmbeddingServiceSafetyTest {
    @Test void neverSendsFarmerObservationsToEmbeddingProviderInDemoModeEvenIfKeyExists() {
        RestClient.Builder builder = mock(RestClient.Builder.class);
        KnowledgeEmbeddingService service = new KnowledgeEmbeddingService(
                "configured-but-not-used", "embedding-model", "https://provider.invalid/v1",
                new ObjectMapper(), builder, 100, 100);
        service.setAiEnabled(true);
        service.setDemoMode(true);

        assertTrue(service.embed("cow having trouble breathing").isEmpty());
        verifyNoInteractions(builder);
    }

    @Test void neverCallsEmbeddingProviderWhenAiIsDisabled() {
        RestClient.Builder builder = mock(RestClient.Builder.class);
        KnowledgeEmbeddingService service = new KnowledgeEmbeddingService(
                "configured-but-not-used", "embedding-model", "https://provider.invalid/v1",
                new ObjectMapper(), builder, 100, 100);
        service.setDemoMode(false);
        service.setAiEnabled(false);

        assertTrue(service.embed("farmer observation").isEmpty());
        verifyNoInteractions(builder);
    }
}
