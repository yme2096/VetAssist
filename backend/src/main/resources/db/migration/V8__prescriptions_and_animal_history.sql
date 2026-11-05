ALTER TABLE health_assessment ADD COLUMN animal_id BIGINT REFERENCES animal(id);
CREATE INDEX idx_assessment_animal_created ON health_assessment(animal_id,created_at DESC);

CREATE TABLE prescriptions (
 id BIGSERIAL PRIMARY KEY,
 consultation_id BIGINT NOT NULL REFERENCES consultations(id),
 animal_id BIGINT NOT NULL REFERENCES animal(id),
 farmer_id BIGINT NOT NULL REFERENCES app_users(id),
 veterinarian_id BIGINT NOT NULL REFERENCES app_users(id),
 notes VARCHAR(3000),
 issued_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_prescription_animal_issued ON prescriptions(animal_id,issued_at DESC);
CREATE INDEX idx_prescription_consultation ON prescriptions(consultation_id,issued_at DESC);
CREATE TABLE prescription_items (
 id BIGSERIAL PRIMARY KEY,
 prescription_id BIGINT NOT NULL REFERENCES prescriptions(id) ON DELETE CASCADE,
 medicine_name VARCHAR(200) NOT NULL,
 dose_instruction VARCHAR(500) NOT NULL,
 route VARCHAR(120) NOT NULL,
 frequency VARCHAR(200) NOT NULL,
 duration VARCHAR(200) NOT NULL,
 additional_instructions VARCHAR(1000),
 milk_withdrawal_days INTEGER NOT NULL CHECK(milk_withdrawal_days>=0),
 meat_withdrawal_days INTEGER NOT NULL CHECK(meat_withdrawal_days>=0)
);
