ALTER TABLE consultations ADD COLUMN emergency BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE consultations ADD COLUMN assessment_id BIGINT REFERENCES health_assessment(id);
CREATE INDEX idx_consult_emergency_status ON consultations(emergency,status,created_at DESC);

CREATE TABLE emergency_events (
 id BIGSERIAL PRIMARY KEY,
 farmer_id BIGINT NOT NULL REFERENCES app_users(id),
 assessment_id BIGINT NOT NULL UNIQUE REFERENCES health_assessment(id) ON DELETE CASCADE,
 consultation_id BIGINT UNIQUE REFERENCES consultations(id),
 status VARCHAR(20) NOT NULL CHECK(status IN ('DETECTED','REQUESTED','ACCEPTED','COMPLETED','CANCELLED')),
 detected_at TIMESTAMP WITH TIME ZONE NOT NULL,
 escalated_at TIMESTAMP WITH TIME ZONE,
 accepted_at TIMESTAMP WITH TIME ZONE,
 completed_at TIMESTAMP WITH TIME ZONE,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_emergency_farmer ON emergency_events(farmer_id,detected_at DESC);
