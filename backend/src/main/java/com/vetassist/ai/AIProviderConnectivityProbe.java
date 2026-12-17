package com.vetassist.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.time.Duration;
import java.util.*;

@Component
@ConditionalOnProperty(name = "vetassist.ai-connectivity-probe-on-startup", havingValue = "true")
public class AIProviderConnectivityProbe {
    private static final Logger log = LoggerFactory.getLogger(AIProviderConnectivityProbe.class);
    private final String key, model, url, provider;
    private final RestClient.Builder client;
    private final ObjectMapper json;

    public AIProviderConnectivityProbe(@Value("${vetassist.openai-api-key:}") String key,
            @Value("${vetassist.openai-model:}") String model,
            @Value("${vetassist.openai-base-url:}") String url,
            @Value("${vetassist.ai-provider:}") String provider, RestClient.Builder client, ObjectMapper json) {
        this.key=key; this.model=model; this.url=url; this.provider=provider; this.client=client; this.json=json;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void probeAfterApplicationReady() {
        Thread.ofVirtual().name("vetassist-ai-connectivity-probe").start(() -> {
            if (!"groq".equalsIgnoreCase(provider) || !"https://api.groq.com/openai/v1".equals(url)
                    || key.isBlank() || model.isBlank()) {
                log.warn("AI_SYNTHETIC_PROBE result=CONFIGURATION_UNAVAILABLE");
                return;
            }
            probe("en", "Synthetic cow, age 4. Previous observation: reduced appetite. Current update: occasional cough.");
            probe("te", "కృత్రిమ గేదె, వయస్సు 3 సంవత్సరాలు. గత వివరాలు: ఆకలి తగ్గింది. కొత్త సమాచారం: అప్పుడప్పుడు దగ్గు.");
        });
    }

    private void probe(String language, String observations) {
        try {
            SimpleClientHttpRequestFactory factory=new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(5)); factory.setReadTimeout(Duration.ofSeconds(30));
            String instruction="Synthetic integration test only. Return JSON with summary and question strings in "
                + (language.equals("te") ? "Telugu" : "English")
                + ". Summarize only the supplied animal details, previous observation and current update. "
                + "Ask one neutral question about the update. Do not diagnose, prescribe, give doses or treatment.";
            Map<?,?> response=client.clone().baseUrl(url).requestFactory(factory)
                .defaultHeader("Authorization","Bearer "+key).build().post().uri("/chat/completions")
                .body(Map.of("model",model,"temperature",0,"max_completion_tokens",1024,
                    "response_format",Map.of("type","json_object"),
                    "messages",List.of(Map.of("role","system","content",instruction),Map.of("role","user","content",observations))))
                .retrieve().body(Map.class);
            Map<?,?> choice=(Map<?,?>)((List<?>)response.get("choices")).getFirst();
            if (!"stop".equals(choice.get("finish_reason"))) throw new IllegalArgumentException();
            Map<?,?> message=(Map<?,?>)choice.get("message");
            Map<?,?> answer=json.readValue((String)message.get("content"),Map.class);
            if (!answer.keySet().equals(Set.of("summary","question"))
                    || !(answer.get("summary") instanceof String summary) || summary.isBlank()
                    || !(answer.get("question") instanceof String question) || question.isBlank()
                    || summary.length()>700 || question.length()>250
                    || (language.equals("te") && summary.codePoints().noneMatch(c -> c>=0x0C00 && c<=0x0C7F)))
                throw new IllegalArgumentException();
            log.info("AI_SYNTHETIC_PROBE result=CONNECTED provider=groq model={} language={} syntheticAnswer={}",
                    model,language,json.writeValueAsString(answer));
        } catch (Exception ex) {
            String reason=ex instanceof org.springframework.web.client.RestClientResponseException r
                ? "http-"+r.getStatusCode().value() : ex.getClass().getSimpleName();
            log.warn("AI_SYNTHETIC_PROBE result=UNAVAILABLE language={} reason={}",language,reason);
        }
    }
}