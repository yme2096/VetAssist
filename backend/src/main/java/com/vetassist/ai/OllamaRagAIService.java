package com.vetassist.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.dto.AssessmentRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Uses Ollama's local OpenAI-compatible chat endpoint and the same strict safety/RAG validation as OpenAI. */
@Service
@ConditionalOnExpression("'${vetassist.demo-mode:true}' == 'false' && '${vetassist.ai-enabled:false}' == 'true' && '${vetassist.ai-provider:openai}' == 'ollama'")
public class OllamaRagAIService implements AIService {
    private final OpenAiRagAIService validatedChatAdapter;
    @org.springframework.beans.factory.annotation.Autowired
    public OllamaRagAIService(
            @Value("${vetassist.ollama-model:qwen2.5:3b}") String model,
            @Value("${vetassist.ollama-base-url:http://host.docker.internal:11434}") String baseUrl,
            ObjectMapper mapper,
            RestClient.Builder clientBuilder,
            @Value("${vetassist.ollama-connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${vetassist.ollama-read-timeout-ms:45000}") int readTimeoutMs,
            @Value("${vetassist.ai-vision-enabled:false}") boolean visionEnabled,
            @Value("${vetassist.ai-max-output-tokens:256}") int maxOutputTokens) {
        this.validatedChatAdapter = new OpenAiRagAIService("ollama", model, openAiCompatibleUrl(baseUrl),
                mapper, clientBuilder, connectTimeoutMs, readTimeoutMs, "OLLAMA_RAG", visionEnabled, maxOutputTokens);
    }

    public OllamaRagAIService(String model, String baseUrl, ObjectMapper mapper, RestClient.Builder clientBuilder,
                              int connectTimeoutMs, int readTimeoutMs) {
        this(model, baseUrl, mapper, clientBuilder, connectTimeoutMs, readTimeoutMs, false, 256);
    }

    @Override
    public Map<String, Object> analyze(AssessmentRequest request, boolean emergency) {
        return validatedChatAdapter.analyze(request, emergency);
    }

    @Override
    public Map<String, Object> analyze(AssessmentRequest request, boolean emergency,
                                       List<Map<String, String>> sources, String imageType, byte[] imageData) {
        return validatedChatAdapter.analyze(request, emergency, sources, imageType, imageData);
    }

    @Override
    public Map<String,Object> composeConversation(AssessmentRequest request,String message,
            List<Map<String,String>> messages,List<Map<String,String>> sources,List<String> history) {
        return validatedChatAdapter.composeConversation(request,message,messages,sources,history);
    }

    private static String openAiCompatibleUrl(String baseUrl) {
        String normalized = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        if (normalized.isBlank()) normalized = "http://host.docker.internal:11434";
        return normalized.endsWith("/v1") ? normalized : normalized + "/v1";
    }
}
