ALTER TABLE clinical_review_records ADD COLUMN corrected_from_id BIGINT REFERENCES clinical_review_records(id);
CREATE TABLE clinical_recommendation_reviews (
    id BIGSERIAL PRIMARY KEY,
    protocol_id BIGINT NOT NULL REFERENCES clinical_review_records(id),
    recommendation_key VARCHAR(36) NOT NULL,
    language VARCHAR(2) NOT NULL CHECK (language IN ('en','te')),
    decision VARCHAR(8) NOT NULL CHECK (decision IN ('APPROVED','REJECTED')),
    reviewer_id BIGINT NOT NULL REFERENCES app_users(id),
    reviewer_license VARCHAR(120) NOT NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    review_note VARCHAR(1000) NOT NULL,
    UNIQUE(protocol_id, recommendation_key, language)
);
CREATE INDEX idx_clinical_rec_protocol ON clinical_recommendation_reviews(protocol_id);