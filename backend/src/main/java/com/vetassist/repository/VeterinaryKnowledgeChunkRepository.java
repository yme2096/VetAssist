package com.vetassist.repository;
import com.vetassist.entity.VeterinaryKnowledgeChunk;import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface VeterinaryKnowledgeChunkRepository extends JpaRepository<VeterinaryKnowledgeChunk,Long>{List<VeterinaryKnowledgeChunk> findAllBySource_StatusAndEmbeddingJsonIsNotNull(String status);}
