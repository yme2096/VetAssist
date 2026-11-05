CREATE TABLE app_users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30),
    role VARCHAR(20) NOT NULL CHECK (role IN ('FARMER','VETERINARIAN','ADMIN')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE refresh_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_refresh_sessions_user_id ON refresh_sessions(user_id);

CREATE TABLE animal (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES app_users(id),
    name VARCHAR(255),
    animal_type VARCHAR(255),
    breed VARCHAR(255),
    age DOUBLE PRECISION,
    sex VARCHAR(255),
    weight DOUBLE PRECISION,
    pregnancy_status VARCHAR(255),
    notes VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_animal_owner_id ON animal(owner_id);

CREATE TABLE health_assessment (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES app_users(id),
    animal_name VARCHAR(255),
    animal_type VARCHAR(255),
    breed VARCHAR(255),
    age DOUBLE PRECISION,
    sex VARCHAR(255),
    description VARCHAR(3000),
    duration VARCHAR(255),
    eating_status VARCHAR(255),
    drinking_status VARCHAR(255),
    standing_normally BOOLEAN,
    breathing_normal BOOLEAN,
    temperature DOUBLE PRECISION,
    getting_worse BOOLEAN,
    other_animals_affected BOOLEAN,
    risk_level VARCHAR(255),
    vet_recommendation VARCHAR(255),
    emergency BOOLEAN,
    ai_result VARCHAR(12000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_health_assessment_owner_created ON health_assessment(owner_id,created_at DESC);

CREATE TABLE health_assessment_symptoms (
    health_assessment_id BIGINT NOT NULL REFERENCES health_assessment(id) ON DELETE CASCADE,
    symptoms VARCHAR(255)
);
CREATE INDEX idx_assessment_symptoms_assessment ON health_assessment_symptoms(health_assessment_id);
