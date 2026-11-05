ALTER TABLE app_users ADD COLUMN available_for_consultations BOOLEAN NOT NULL DEFAULT TRUE;
CREATE TABLE consultation_declines (
 id BIGSERIAL PRIMARY KEY,
 consultation_id BIGINT NOT NULL REFERENCES consultations(id) ON DELETE CASCADE,
 veterinarian_id BIGINT NOT NULL REFERENCES app_users(id),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 CONSTRAINT uq_consultation_decline UNIQUE(consultation_id,veterinarian_id)
);
