# Database design

Flyway migrations V1–V15 define the PostgreSQL schema on `feature/production-completion`. V13 adds single-use account-action tokens and email outbox, V14 adds veterinarian-reviewable knowledge chunks and optional embeddings, and V15 adds security event records. PostgreSQL 16 is used in Compose; backend integration tests validate migrations against H2 PostgreSQL mode. Hibernate runs with `ddl-auto=validate`, so future schema changes belong in a new migration.

```mermaid
erDiagram
  APP_USERS ||--o{ REFRESH_SESSIONS : owns
  APP_USERS ||--o| FARMS : owns
  APP_USERS ||--o{ ANIMAL : owns
  APP_USERS ||--o{ HEALTH_ASSESSMENT : owns
  ANIMAL ||--o{ HEALTH_ASSESSMENT : relates
  HEALTH_ASSESSMENT ||--o{ HEALTH_ASSESSMENT_SYMPTOMS : includes
  HEALTH_ASSESSMENT ||--o| EMERGENCY_EVENTS : may_escalate
  APP_USERS ||--o{ CONSULTATIONS : farmer_or_vet
  ANIMAL ||--o{ CONSULTATIONS : context
  CONSULTATIONS ||--o{ CONSULTATION_MESSAGES : retains
  CONSULTATIONS ||--o{ CONSULTATION_CALLS : signals
  CONSULTATIONS ||--o{ PRESCRIPTIONS : issues
  PRESCRIPTIONS ||--o{ PRESCRIPTION_ITEMS : contains
  ANIMAL ||--o{ VACCINATION_RECORDS : preventive_care
  APP_USERS ||--o{ VETERINARIAN_CREDENTIALS : uploads
  APP_USERS ||--o{ AUDIT_LOGS : actor
  CONSULTATIONS ||--o{ CONSULTATION_DECLINES : per_vet_decline
```

The schema also includes veterinarian credential review, reviewed AI knowledge sources, in-app notifications/reminders, audit logs, account refresh sessions, and verification/location fields. Farmers own animals and assessments; consultation participants and assigned veterinarians are checked in services. Prescription items store veterinarian-authored dose instructions, duration, and milk/meat withdrawal days. Reminder delivery is currently in-app; there is no external SMS/email adapter.

The ER view is intentionally simplified; inspect `backend/src/main/resources/db/migration/` for authoritative columns, constraints and indexes. Never edit an applied migration: add a new versioned migration instead.
