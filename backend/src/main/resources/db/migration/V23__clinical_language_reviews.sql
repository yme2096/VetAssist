ALTER TABLE clinical_review_records ADD COLUMN review_en_by BIGINT REFERENCES app_users(id);
ALTER TABLE clinical_review_records ADD COLUMN review_en_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE clinical_review_records ADD COLUMN review_en_license VARCHAR(120);
ALTER TABLE clinical_review_records ADD COLUMN review_en_note VARCHAR(1000);
ALTER TABLE clinical_review_records ADD COLUMN review_te_by BIGINT REFERENCES app_users(id);
ALTER TABLE clinical_review_records ADD COLUMN review_te_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE clinical_review_records ADD COLUMN review_te_license VARCHAR(120);
ALTER TABLE clinical_review_records ADD COLUMN review_te_note VARCHAR(1000);
