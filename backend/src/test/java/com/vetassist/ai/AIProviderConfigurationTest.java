package com.vetassist.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AIProviderConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ProviderConfiguration.class)
            .withPropertyValues(
                    "vetassist.demo-mode=false",
                    "vetassist.ai-enabled=true",
                    "vetassist.ai-provider=groq",
                    "vetassist.openai-api-key=synthetic-key",
                    "vetassist.openai-model=qwen/qwen3.8-27b",
                    "vetassist.openai-base-url=https://api.groq.com/openai/v1");

    @Test
    void groqSelectsTheSharedValidatedAdapterOnlyOutsideDemoMode() {
        runner.run(context -> {
            assertNull(context.getStartupFailure(), () -> String.valueOf(context.getStartupFailure()));
            assertInstanceOf(OpenAiRagAIService.class, context.getBean(AIService.class));
            assertEquals(1, context.getBeansOfType(AIService.class).size());
        });
    }

    @Configuration
    @Import({OpenAiRagAIService.class, OllamaRagAIService.class, AIUnavailableService.class})
    static class ProviderConfiguration {
        @Bean ObjectMapper objectMapper() { return new ObjectMapper(); }
        @Bean RestClient.Builder restClientBuilder() { return RestClient.builder(); }
    }
}
