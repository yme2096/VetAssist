ALTER TABLE health_assessment ADD COLUMN submission_key VARCHAR(36);
CREATE UNIQUE INDEX uq_assessment_owner_submission ON health_assessment(owner_id, submission_key);
