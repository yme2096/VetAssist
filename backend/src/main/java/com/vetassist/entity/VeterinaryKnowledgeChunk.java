package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="veterinary_knowledge_chunks",uniqueConstraints=@UniqueConstraint(columnNames={"source_id","chunk_index"}))
public class VeterinaryKnowledgeChunk{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="source_id",nullable=false) public VeterinaryKnowledgeSource source;
 @Column(name="chunk_index",nullable=false) public int chunkIndex;
 @Column(nullable=false,columnDefinition="text") public String content;
 @Column(name="embedding_json",columnDefinition="text") public String embeddingJson;
 @Column(name="embedding_model",length=120) public String embeddingModel;
 @Column(name="created_at",nullable=false,updatable=false) public Instant createdAt=Instant.now();
}
