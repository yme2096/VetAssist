CREATE TABLE clinical_review_records (
 id BIGSERIAL PRIMARY KEY,
 series_id UUID NOT NULL,
 version INTEGER NOT NULL CHECK (version > 0),
 record_type VARCHAR(20) NOT NULL CHECK (record_type IN ('PROTOCOL','MEDICINE')),
 topic VARCHAR(80) NOT NULL,
 species VARCHAR(80) NOT NULL,
 title VARCHAR(200) NOT NULL,
 content_json TEXT NOT NULL,
 status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','APPROVED','REJECTED','SUPERSEDED')),
 submitted_by BIGINT NOT NULL REFERENCES app_users(id),
 submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
 reviewed_by BIGINT REFERENCES app_users(id),
 reviewed_at TIMESTAMP WITH TIME ZONE,
 reviewer_license VARCHAR(120),
 review_note VARCHAR(1000),
 UNIQUE(series_id, version)
);
CREATE INDEX clinical_review_lookup ON clinical_review_records(record_type,status,topic,species);