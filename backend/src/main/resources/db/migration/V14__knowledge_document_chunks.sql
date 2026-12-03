CREATE TABLE veterinary_knowledge_chunks (
 id BIGSERIAL PRIMARY KEY,
 source_id BIGINT NOT NULL REFERENCES veterinary_knowledge_sources(id) ON DELETE CASCADE,
 chunk_index INTEGER NOT NULL,
 content TEXT NOT NULL,
 embedding_json TEXT,
 embedding_model VARCHAR(120),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
 CONSTRAINT uq_knowledge_chunk UNIQUE(source_id,chunk_index)
);
CREATE INDEX idx_knowledge_chunks_source ON veterinary_knowledge_chunks(source_id,chunk_index);
