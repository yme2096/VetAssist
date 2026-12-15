CREATE TABLE guest_health_cases (
    id UUID PRIMARY KEY,
    session_hash VARCHAR(64) NOT NULL UNIQUE,
    assessment_json TEXT NOT NULL,
    result_json TEXT NOT NULL,
    messages_json TEXT NOT NULL,
    emergency BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    claimed_owner_id BIGINT REFERENCES app_users(id),
    linked_animal_id BIGINT REFERENCES animal(id),
    linked_assessment_id BIGINT REFERENCES health_assessment(id)
);
CREATE INDEX idx_guest_health_cases_expiry ON guest_health_cases(expires_at);
