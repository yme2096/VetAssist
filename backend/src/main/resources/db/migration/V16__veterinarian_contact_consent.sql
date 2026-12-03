ALTER TABLE app_users ADD COLUMN clinic_name VARCHAR(160);
ALTER TABLE app_users ADD COLUMN contact_sharing_consented BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_users ADD COLUMN contact_sharing_updated_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_users_public_vet_discovery
    ON app_users (role, active, verification_status, contact_sharing_consented, clinic_latitude, clinic_longitude);
