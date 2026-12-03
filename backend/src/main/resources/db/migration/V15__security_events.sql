CREATE TABLE security_events (
 id BIGSERIAL PRIMARY KEY,
 event_type VARCHAR(60) NOT NULL,
 subject_hash VARCHAR(64),
 source_ip VARCHAR(64),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_security_events_created ON security_events(created_at DESC);
