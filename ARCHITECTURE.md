# Architecture

VetAssist is a React/Vite client and a Spring Boot modular monolith. Spring Security validates signed JWTs and role/ownership checks are applied in API services. PostgreSQL is the Compose database; Flyway migrations currently run through V12 and Hibernate validates the resulting schema. H2 is used for fast integration tests.

## Optional local inference

When `DEMO_MODE=false`, `AI_ENABLED=true`, and `AI_PROVIDER=ollama`, Spring selects `OllamaRagAIService`. It uses Ollama's OpenAI-compatible chat completions API over `OLLAMA_BASE_URL`, reuses the same retrieved veterinarian-reviewed sources, strict response validation, timeouts, bilingual formatting, and unavailable fallback as the OpenAI adapter. The React app never contacts Ollama directly. The default Docker host bridge is `host.docker.internal`; Ollama is not a published Compose service. Provider outage does not change the independent emergency detector or escalation path. `qwen2.5:3b` has not been installed/live-tested in this environment.

```mermaid
flowchart LR
  Web[React farmer / veterinarian / admin portal] -->|JWT REST| API[Spring Boot API]
  API --> Auth[Auth, roles, ownership, audit]
  API --> Assess[Assessment + reviewed-source retrieval]
  Assess --> Emergency[Independent deterministic emergency rules]
  Assess --> AI[Configurable OpenAI adapter / safe unavailable fallback]
  API --> Consultation[Consultations, persistent chat, call signaling]
  API --> Care[Animal timeline, prescriptions, reminders]
  API --> Discovery[Verified clinic radius search / geocoding]
  API --> DB[(PostgreSQL + Flyway)]
  API -. external credentials .-> Provider[OpenAI / Maps / TURN / optional ClamAV]
```

The AI adapter cannot set emergency status. It returns only a short grounded summary and neutral follow-up questions; output that fails the validator falls back to safe guidance. Reviewed knowledge entries are managed separately and must be approved by a verified veterinarian. Emergency detection and escalation remain available when no AI key is configured.

Consultation requests use an atomic conditional database update for acceptance. Declines are scoped to each veterinarian, so a request remains visible to other providers. Chat messages, call state/signaling, prescriptions, assessments, emergency events, vaccination records, reminders, and audit events persist in PostgreSQL.

Location search computes straight-line distance from stored coordinates; clinic address geocoding uses the configured Maps-compatible provider. The current discovery UI opens directions in Google Maps and does not embed a live map or show verified clinic opening hours. WebRTC uses browser media APIs and persisted REST polling for signaling; TURN credentials are optional and required for reliable connectivity on restrictive networks.

See [DATABASE_DESIGN.md](DATABASE_DESIGN.md), [API_DOCUMENTATION.md](API_DOCUMENTATION.md), and [DEPLOYMENT.md](DEPLOYMENT.md) for schema, routes, configuration and operational limitations.
