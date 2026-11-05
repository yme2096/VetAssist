CREATE TABLE admin_audit_log (
 id BIGSERIAL PRIMARY KEY,
 actor_id BIGINT REFERENCES app_users(id),
 action VARCHAR(80) NOT NULL,
 target_type VARCHAR(80) NOT NULL,
 target_id BIGINT,
 details VARCHAR(2000),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_admin_audit_created ON admin_audit_log(created_at DESC);
