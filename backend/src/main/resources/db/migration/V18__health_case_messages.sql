ALTER TABLE health_assessment ADD COLUMN case_status VARCHAR(32) NOT NULL DEFAULT 'ONGOING';
UPDATE health_assessment SET case_status = 'AWAITING_VETERINARIAN' WHERE emergency = TRUE;

CREATE TABLE health_assessment_message (
    id BIGSERIAL PRIMARY KEY,
    assessment_id BIGINT NOT NULL REFERENCES health_assessment(id) ON DELETE CASCADE,
    sender VARCHAR(16) NOT NULL,
    body VARCHAR(3000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_health_assessment_message_case_time
    ON health_assessment_message(assessment_id, created_at, id);
