package com.vetassist.service;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class KnowledgeEmbeddingServiceTest{
 @Test void cosineRanksSimilarVectorsAndRejectsInvalidDimensions(){assertEquals(1,KnowledgeEmbeddingService.cosine(new float[]{1,0},new float[]{1,0}),0.0001);assertEquals(0,KnowledgeEmbeddingService.cosine(new float[]{1,0},new float[]{0,1}),0.0001);assertEquals(-1,KnowledgeEmbeddingService.cosine(new float[]{1},new float[]{1,2}));}
}
