package com.vetassist.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Optional one-shot, non-clinical startup probe for verifying provider credentials without reviewed knowledge. */
@Component
@ConditionalOnProperty(name = "vetassist.ai-connectivity-probe-on-startup", havingValue = "true")
public class AIProviderConnectivityProbe {
    private static final Logger log = LoggerFactory.getLogger(AIProviderConnectivityProbe.class);
    private final ObjectProvider<AIService> aiServices;

    public AIProviderConnectivityProbe(ObjectProvider<AIService> aiServices) {
        this.aiServices = aiServices;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void probeAfterApplicationReady() {
        Thread.ofVirtual().name("vetassist-ai-connectivity-probe").start(() -> {
            AIService service = aiServices.getIfAvailable();
            if (service instanceof OpenAiRagAIService compatibleProvider) {
                Map<String, Object> outcome = compatibleProvider.connectivityProbe();
                log.info("AI_CONNECTIVITY_PROBE result={} provider={} model={} reason={}",
                        outcome.get("status"), outcome.get("provider"), outcome.get("model"), outcome.getOrDefault("reason", "none"));
            } else {
                log.warn("AI_CONNECTIVITY_PROBE result=AI_NOT_CONFIGURED");
            }
        });
    }
}
