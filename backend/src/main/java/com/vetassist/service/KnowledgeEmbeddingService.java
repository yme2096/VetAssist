package com.vetassist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;
import java.util.*;

@Service
public class KnowledgeEmbeddingService {
    private final String key, model, url;
    private final ObjectMapper json;
    private final RestClient.Builder builder;
    private final int connectMs, readMs;
    private boolean aiEnabled;
    private boolean demoMode = true;
    private String aiProvider = "openai";

    public KnowledgeEmbeddingService(@Value("${vetassist.openai-api-key:}") String key,
            @Value("${vetassist.embedding-model:text-embedding-3-small}") String model,
            @Value("${vetassist.openai-base-url:https://api.openai.com/v1}") String url,
            ObjectMapper json, RestClient.Builder builder,
            @Value("${vetassist.openai-connect-timeout-ms:3000}") int connectMs,
            @Value("${vetassist.openai-read-timeout-ms:10000}") int readMs) {
        this.key=key; this.model=model; this.url=url; this.json=json; this.builder=builder;
        this.connectMs=connectMs; this.readMs=readMs;
    }

    @Value("${vetassist.ai-enabled:false}") public void setAiEnabled(boolean value) { aiEnabled=value; }
    @Value("${vetassist.demo-mode:true}") public void setDemoMode(boolean value) { demoMode=value; }
    @Value("${vetassist.ai-provider:openai}") public void setAiProvider(String value) { aiProvider=value; }

    /** Patient text is never sent to OpenAI for embeddings in demo mode or while AI is disabled. */
    public Optional<float[]> embed(String text) {
        if (demoMode || !aiEnabled || !"openai".equalsIgnoreCase(aiProvider) || key.isBlank() || text==null || text.isBlank()) return Optional.empty();
        try {
            var factory=new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofMillis(connectMs)); factory.setReadTimeout(Duration.ofMillis(readMs));
            var response=builder.clone().requestFactory(factory).baseUrl(url)
                    .defaultHeader("Authorization","Bearer "+key).build().post().uri("/embeddings")
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("model",model,"input",text))
                    .retrieve().body(JsonNode.class);
            JsonNode values=response==null?null:response.path("data").path(0).path("embedding");
            if(values==null||!values.isArray()||values.size()<16||values.size()>8192)return Optional.empty();
            float[] vector=new float[values.size()];
            for(int i=0;i<vector.length;i++){double value=values.get(i).asDouble(Double.NaN);if(!Double.isFinite(value))return Optional.empty();vector[i]=(float)value;}
            return Optional.of(vector);
        } catch(Exception ignored) { return Optional.empty(); }
    }

    public String model(){return model;}
    public String encode(float[] vector){try{return json.writeValueAsString(vector);}catch(Exception e){throw new IllegalStateException(e);}}
    public float[] decode(String encoded){try{double[] d=json.readValue(encoded,double[].class);float[] f=new float[d.length];for(int i=0;i<d.length;i++)f[i]=(float)d[i];return f;}catch(Exception e){return new float[0];}}
    public static double cosine(float[] a,float[] b){if(a.length==0||a.length!=b.length)return -1;double dot=0,na=0,nb=0;for(int i=0;i<a.length;i++){dot+=a[i]*b[i];na+=a[i]*a[i];nb+=b[i]*b[i];}return na==0||nb==0?-1:dot/(Math.sqrt(na)*Math.sqrt(nb));}
}
