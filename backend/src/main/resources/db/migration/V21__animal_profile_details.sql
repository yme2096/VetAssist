ALTER TABLE animal ADD COLUMN milk_production_status VARCHAR(120);
ALTER TABLE animal ADD COLUMN medical_conditions VARCHAR(2000);
ALTER TABLE animal ADD COLUMN current_medicines VARCHAR(2000);
CREATE TABLE animal_photos (
 animal_id BIGINT PRIMARY KEY REFERENCES animal(id) ON DELETE CASCADE,
 image_data BYTEA NOT NULL,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
