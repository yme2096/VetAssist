package com.vetassist.service;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;import org.springframework.test.web.client.MockRestServiceServer;import org.springframework.web.client.RestClient;
class KnowledgeEmbeddingServiceTest{
 @Test void cosineRanksSimilarVectorsAndRejectsInvalidDimensions(){assertEquals(1,KnowledgeEmbeddingService.cosine(new float[]{1,0},new float[]{1,0}),0.0001);assertEquals(0,KnowledgeEmbeddingService.cosine(new float[]{1,0},new float[]{0,1}),0.0001);assertEquals(-1,KnowledgeEmbeddingService.cosine(new float[]{1},new float[]{1,2}));}
 @Test void groqDoesNotSendPatientTextToTheOpenAiEmbeddingEndpoint(){RestClient.Builder builder=RestClient.builder();MockRestServiceServer server=MockRestServiceServer.bindTo(builder).build();KnowledgeEmbeddingService service=new KnowledgeEmbeddingService("groq-secret","embedding-model","https://api.groq.test/openai/v1",new ObjectMapper(),builder,100,100);service.setAiEnabled(true);service.setDemoMode(false);service.setAiProvider("groq");assertTrue(service.embed("synthetic cough observation").isEmpty());server.verify();}
}
