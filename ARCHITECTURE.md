# Architecture

VetAssist is a React/Vite client and a Spring Boot modular monolith. Spring Security validates signed JWTs and role/ownership checks are applied in API services. PostgreSQL is the Compose database; Flyway migrations currently run through V16 on `feature/production-completion` and Hibernate validates the resulting schema. H2 is used for integration tests.

## Optional local inference

When `DEMO_MODE=false`, `AI_ENABLED=true`, and `AI_PROVIDER=ollama`, Spring selects `OllamaRagAIService`. It uses Ollama's OpenAI-compatible chat completions API over `OLLAMA_BASE_URL`, reuses the same retrieved veterinarian-reviewed sources, strict response validation, timeouts, bilingual formatting, and unavailable fallback as the OpenAI adapter. The React app never contacts Ollama directly. The default Docker host bridge is `host.docker.internal`; Ollama is not a published Compose service. Provider outage does not change the independent emergency detector or escalation path. The `qwen2.5:3b` model returned structured output to a direct Ollama endpoint request with synthetic input; its integration through the authenticated VetAssist assessment API and its clinical quality remain unverified.

```mermaid
flowchart LR
  Web[React farmer / veterinarian / admin portal] -->|JWT REST| API[Spring Boot API]
  API --> Auth[Auth, roles, ownership, audit]
  API --> Assess[Assessment + reviewed-source retrieval]
  Assess --> Emergency[Independent deterministic emergency rules]
  Assess --> AI[Configurable OpenAI adapter / safe unavailable fallback]
  API --> Consultation[Consultations and persistent text chat]
  API --> Care[Animal timeline, prescriptions, reminders]
  API --> Discovery[Verified clinic radius search / geocoding]
  API --> DB[(PostgreSQL + Flyway)]
  API -. external credentials .-> Provider[OpenAI / Maps / optional ClamAV / SMTP]
```

The AI adapter cannot set emergency status. It returns only a short grounded summary and neutral follow-up questions; output that fails the validator falls back to safe guidance. Reviewed knowledge entries are managed separately and must be approved by a verified veterinarian. Emergency detection and escalation remain available when no AI key is configured.

Consultation requests use an atomic conditional database update for acceptance. Declines are scoped to each veterinarian, so a request remains visible to other providers. Chat messages, prescriptions, assessments, emergency events, vaccination records, reminders, and audit events persist in PostgreSQL. Video-call signaling APIs and UI are removed from the active product; the already-applied V11 tables remain as unused historical schema for compatibility.

Location search computes straight-line distance from stored coordinates; clinic address geocoding uses the configured Maps-compatible provider. The current discovery UI opens directions in Google Maps and does not embed a live map or show verified clinic opening hours.

See [DATABASE_DESIGN.md](DATABASE_DESIGN.md), [API_DOCUMENTATION.md](API_DOCUMENTATION.md), and [DEPLOYMENT.md](DEPLOYMENT.md) for schema, routes, configuration and operational limitations.

## Branch hardening (2026-11-05)

`AI_VISION_ENABLED` is a server-side opt-in defaulting to false. OpenAI/Ollama adapters reject attached images before provider calls when it is disabled; emergency rules bypass provider calls and report the image as not analyzed. Frontend nginx applies a restrictive CSP and camera/microphone/geolocation Permissions-Policy; production Caddy also emits HSTS. The backend runtime uses numeric unprivileged UID 10001. These controls were exercised in unit tests, an isolated Docker stack and an nginx header check; no production environment was tested.
