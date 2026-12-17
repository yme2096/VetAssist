ALTER TABLE clinical_review_records ADD COLUMN withdrawn_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE clinical_review_records ADD COLUMN withdrawn_by BIGINT REFERENCES app_users(id);
ALTER TABLE clinical_review_records ADD COLUMN withdrawal_note VARCHAR(1000);
ALTER TABLE veterinary_knowledge_sources ADD COLUMN withdrawn_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE veterinary_knowledge_sources ADD COLUMN withdrawn_by BIGINT REFERENCES app_users(id);
ALTER TABLE veterinary_knowledge_sources ADD COLUMN withdrawal_note VARCHAR(1000);
