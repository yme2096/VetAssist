ALTER TABLE app_users ADD COLUMN verification_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED';
ALTER TABLE app_users ADD COLUMN professional_license VARCHAR(120);
ALTER TABLE app_users ADD COLUMN practice_address VARCHAR(120);
UPDATE app_users SET verification_status='PENDING' WHERE role='VETERINARIAN';

CREATE TABLE vet_credentials (
    id BIGSERIAL PRIMARY KEY,
    veterinarian_id BIGINT NOT NULL UNIQUE REFERENCES app_users(id) ON DELETE CASCADE,
    document_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    document_data BYTEA NOT NULL,
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    review_note VARCHAR(1000)
);
