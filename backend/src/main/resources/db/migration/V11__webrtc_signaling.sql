CREATE TABLE call_sessions (
 id BIGSERIAL PRIMARY KEY,
 consultation_id BIGINT NOT NULL REFERENCES consultations(id),
 initiator_id BIGINT NOT NULL REFERENCES app_users(id),
 status VARCHAR(20) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_call_consultation_created ON call_sessions(consultation_id, created_at DESC);
CREATE TABLE call_signals (
 id BIGSERIAL PRIMARY KEY,
 call_id BIGINT NOT NULL REFERENCES call_sessions(id) ON DELETE CASCADE,
 sender_id BIGINT NOT NULL REFERENCES app_users(id),
 signal_type VARCHAR(20) NOT NULL,
 payload TEXT,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_call_signals_call_id ON call_signals(call_id,id);
