ALTER TABLE health_assessment ADD COLUMN language VARCHAR(10) NOT NULL DEFAULT 'en';
ALTER TABLE health_assessment ADD COLUMN image_content_type VARCHAR(100);
ALTER TABLE health_assessment ADD COLUMN image_data BYTEA;

CREATE TABLE veterinary_knowledge_sources (
 id BIGSERIAL PRIMARY KEY,
 title VARCHAR(200) NOT NULL,
 species VARCHAR(100),
 topic_tags VARCHAR(500) NOT NULL,
 source_url VARCHAR(1000),
 content TEXT NOT NULL,
 status VARCHAR(20) NOT NULL CHECK(status IN ('PENDING','APPROVED','REJECTED')),
 submitted_by BIGINT NOT NULL REFERENCES app_users(id),
 reviewed_by BIGINT REFERENCES app_users(id),
 submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
 reviewed_at TIMESTAMP WITH TIME ZONE,
 review_note VARCHAR(1000)
);
CREATE INDEX idx_knowledge_status ON veterinary_knowledge_sources(status,species);
CREATE INDEX idx_knowledge_submitter ON veterinary_knowledge_sources(submitted_by);
