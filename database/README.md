# Database setup

Flyway migration `V1__initial_schema.sql` creates application users, refresh sessions, owned animal records, health assessments, and assessment symptoms. `V2__farmer_farms.sql` adds one farm profile per farmer. Flyway runs in the default and production profiles. Hibernate validates the schema rather than modifying it.

The default local profile uses H2 in PostgreSQL compatibility mode; the database is in memory and is reset when the process exits. Docker Compose runs PostgreSQL 16 with the `prod` profile and persists data in `vetassist-data`.

For a separate PostgreSQL service, set `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `JWT_SECRET` in the API process environment. Existing databases created by the prior Hibernate `ddl-auto=update` demo have no Flyway history and are not automatically upgraded by V1. Back up and migrate such data deliberately; do not point the current production profile at an old populated demo database.
