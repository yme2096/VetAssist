package com.vetassist.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.dto.AssessmentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OllamaRagAIServiceTest {
    private AssessmentRequest request(String language) {
        return new AssessmentRequest("Cow", "A1", null, 4.0, "FEMALE", List.of("cough"), "mild cough",
                "ONE_TO_3_DAYS", "NORMAL", "NORMAL", true, true, null, false, false, language);
    }

    private List<Map<String, String>> reviewedSources() {
        return List.of(Map.of("title", "Reviewed respiratory observation guidance",
                "sourceUrl", "https://example.org/vet-reviewed",
                "excerpt", "Observe breathing and report changes to a veterinarian."));
    }

    @Test
    void usesLocalOpenAiCompatibleEndpointAndSharedOutputValidation() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama-host:11434/v1/chat/completions"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"summary\\\":\\\"The animal has a cough; share when it began with a veterinarian.\\\",\\\"followUpQuestions\\\":[\\\"Has breathing changed?\\\"]}\"}}]}", MediaType.APPLICATION_JSON));

        OllamaRagAIService service = new OllamaRagAIService("qwen2.5:3b", "http://ollama-host:11434",
                new ObjectMapper(), builder, 0, 0);
        Map<String, Object> result = service.analyze(request("en"), true, reviewedSources(), null, null);

        assertEquals("OLLAMA_RAG", result.get("serviceMode"));
        assertEquals("EMERGENCY", result.get("riskLevel"));
        assertEquals("EMERGENCY", result.get("vetRecommendation"));
        server.verify();
    }

    @Test
    void providerOutageKeepsEmergencyEscalationAndSafeFallback() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ollama-host:11434/v1/chat/completions")).andRespond(withServerError());
        OllamaRagAIService service = new OllamaRagAIService("qwen2.5:3b", "http://ollama-host:11434",
                new ObjectMapper(), builder, 0, 0);

        Map<String, Object> result = service.analyze(request("te"), true, reviewedSources(), null, null);

        assertEquals("AI_PROVIDER_UNAVAILABLE", result.get("serviceMode"));
        assertEquals("EMERGENCY", result.get("riskLevel"));
        assertEquals("EMERGENCY", result.get("vetRecommendation"));
        assertTrue(((String) result.get("summary")).contains("అత్యవసర"));
        server.verify();
    }

    @Test
    void doesNotCallProviderWithoutReviewedSources() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OllamaRagAIService service = new OllamaRagAIService("qwen2.5:3b", "http://ollama-host:11434",
                new ObjectMapper(), builder, 0, 0);

        Map<String, Object> result = service.analyze(request("en"), false, List.of(), null, null);

        assertEquals("RAG_SOURCES_UNAVAILABLE", result.get("serviceMode"));
        server.verify();
    }
}
