ALTER TABLE app_users ADD COLUMN clinic_latitude DOUBLE PRECISION;
ALTER TABLE app_users ADD COLUMN clinic_longitude DOUBLE PRECISION;
CREATE INDEX idx_vet_geo ON app_users(role,verification_status,active,clinic_latitude,clinic_longitude);
