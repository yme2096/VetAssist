ALTER TABLE health_assessment_message ADD COLUMN submission_key VARCHAR(36);
CREATE UNIQUE INDEX uq_assessment_message_submission ON health_assessment_message(assessment_id, submission_key);
