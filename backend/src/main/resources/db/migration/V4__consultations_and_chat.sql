CREATE TABLE consultations (
 id BIGSERIAL PRIMARY KEY,
 farmer_id BIGINT NOT NULL REFERENCES app_users(id),
 veterinarian_id BIGINT REFERENCES app_users(id),
 animal_id BIGINT REFERENCES animal(id),
 subject VARCHAR(160) NOT NULL,
 details VARCHAR(3000) NOT NULL,
 status VARCHAR(20) NOT NULL CHECK(status IN ('REQUESTED','ACCEPTED','COMPLETED','CANCELLED')),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_consult_farmer ON consultations(farmer_id,created_at DESC);
CREATE INDEX idx_consult_vet_status ON consultations(veterinarian_id,status,created_at DESC);
CREATE TABLE consultation_messages (
 id BIGSERIAL PRIMARY KEY,
 consultation_id BIGINT NOT NULL REFERENCES consultations(id) ON DELETE CASCADE,
 sender_id BIGINT NOT NULL REFERENCES app_users(id),
 body VARCHAR(4000) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_consult_message_order ON consultation_messages(consultation_id,created_at,id);
