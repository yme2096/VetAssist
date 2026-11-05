CREATE TABLE farms (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL UNIQUE REFERENCES app_users(id),
    name VARCHAR(120) NOT NULL,
    village VARCHAR(120),
    district VARCHAR(120),
    state VARCHAR(120),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    farm_size_acres DOUBLE PRECISION,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
