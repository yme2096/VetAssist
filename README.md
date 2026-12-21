# VetAssist

VetAssist is an early safety-focused livestock health support application. It includes farmer and veterinarian authentication, owner-scoped records, manual veterinarian credential review, consultations, and an optional provider-backed assessment path. It is still an **incomplete, non-production platform**. Do not use it for real clinical decisions or sensitive production records.

**Public restricted demonstration:** <https://vetassist-rc-web.onrender.com>. Use synthetic details only. Assessment guidance remains restricted and depends on configured providers and approved sources. Email and credential scanning are not configured, so dependent workflows are unavailable or fail closed. This site is not clinical advice, emergency service, or production approval.

## Implemented today

- English/Telugu interface with farmer signup/login, a farmer-owned farm profile, and protected farmer routes.
- BCrypt password hashes, short-lived JWT access tokens, refresh-token rotation/revocation, and an environment-driven admin bootstrap account.
- Farmer-only farm and animal CRUD and animal/assessment ownership checks on the backend.
- Veterinarian credential upload with file signature checks, admin review, and verified status enforced for consultation access.
- Consultation request, verified-veterinarian acceptance, completion, and participant-restricted persistent chat (periodic polling, not WebSockets).
- Guided symptom intake and deterministic emergency screening.
- Emergency results show immediate bilingual warnings independently of AI. Approved precautions are shown only when available.
- Configurable OpenAI-compatible Chat Completions adapter for OpenAI or Groq with strict response validation, veterinarian-reviewed source retrieval, English/Telugu output, optional persisted JPEG/PNG input, and browser voice transcription where supported. Image bytes are not sent unless `AI_VISION_ENABLED=true`; emergency rules never send images to AI. Requires provider credentials and veterinarian-approved knowledge content to return grounded AI output.
- Optional server-side Ollama OpenAI-compatible adapter with connection/read timeouts and the same reviewed-source gate/output validator; it never exposes the Ollama port to the browser or Compose network.
- Public veterinarian discovery is limited to active verified clinicians who opt in to share a clinic phone/address; farmers may use browser location or enter coordinates manually.
- Emergency event tracking, timestamps, and urgent consultation escalation to the verified-veterinarian request queue (independent of the AI provider).
- Google-Geocoded veterinarian clinic locations, verified/active radius searches using Haversine distance, and Google Maps directions links. Browser location and `MAPS_API_KEY` are needed for full nearby results.
- Veterinarian-only prescription issuance on an accepted linked-animal consultation, PostgreSQL persistence, withdrawal periods, participant-only PDF downloads, and farmer medical timelines.
- Consultation communication uses persistent text chat. Audio/video calling and its signaling APIs are intentionally disabled because they are outside the current product scope; the historical V11 database migration is retained for installations that already applied it.
- Farmer-entered vaccination, deworming, and follow-up schedules, hourly background reminder generation, and persistent in-app notifications.
- Admin database analytics, farmer/veterinarian account suspension, veterinarian verification audit events, and a recent audit log. Login, registration, and refresh have an in-process per-IP rate limit. Credential uploads support a ClamAV stream scanner and configurable fail-closed mode.
- Flyway schema for PostgreSQL and local H2; Hibernate validates the migrated schema.
- Demo guidance clearly marked in assessment results. With `DEMO_MODE=false`, the app explicitly reports that no AI assessment is generated; it does not silently present the demo response.
- Docker packaging for frontend, backend, and PostgreSQL.

## Run on Windows 11 with Docker Desktop

Install Docker Desktop for Windows and start it. In PowerShell, from the VetAssist folder:

```powershell
Copy-Item .env.example .env
notepad .env
```

Set unique values for `DATABASE_PASSWORD` and `JWT_SECRET` (at least 32 characters for the JWT secret). Optionally set both `ADMIN_EMAIL` and `ADMIN_PASSWORD` to bootstrap the first admin. Do not reuse the example JWT value. Save `.env`, then run:

```powershell
.\start-vetassist.ps1
```

Or double-click `start-vetassist.bat`. Wait for the database, API, and website health checks; open **http://localhost** and register a farmer. Start stops only the app containers, preserving PostgreSQL data:

```powershell
.\stop-vetassist.ps1
```

Run `.\check-vetassist.ps1` for container status and API/database checks. `docker compose logs --tail=100 backend` shows useful backend diagnostics. `docker compose down` also preserves the named PostgreSQL volume. Do not use `docker compose down -v` unless you intentionally want to erase all persisted application data.

The startup scripts require Docker Compose V2, check Docker Engine and required environment settings, validate Compose, detect a port 80 conflict, start services and wait for health. Docker stores PostgreSQL records and credential file bytes in its named volume. Local core workflows do not need API credentials; the base images and npm/Maven dependencies must first be downloaded. External providers and downloading a local AI model require internet access.

`COMPOSE_PROJECT_NAME` defaults to `vetassist-local`; keep it stable because Compose uses it to name the persistent database volume. Changing it selects a different volume and does not move existing records. This default keeps a new local run separate from older Compose data. A pre-existing `vetassist_vetassist-data` volume was found during RC1 verification and was left untouched. If you intend to resume a previous installation, confirm its old project name before changing this setting.

### Optional local Ollama assistant

Install Ollama for Windows from the [official Windows download page](https://ollama.com/download/windows) or run the official PowerShell installer command `irm https://ollama.com/install.ps1 | iex`. This task does not install Ollama or download a model automatically. After installation, open PowerShell and run:

```powershell
ollama pull qwen2.5:3b
ollama list
Invoke-RestMethod http://localhost:11434/api/tags
```

The first command downloads the model and needs internet/storage; wait for it to finish. Ollama runs on the Windows host. In `.env`, set:

```text
DEMO_MODE=false
AI_ENABLED=true
AI_PROVIDER=ollama
OLLAMA_BASE_URL=http://host.docker.internal:11434
OLLAMA_MODEL=qwen2.5:3b
```

Groq can use the same server-side adapter: set `DEMO_MODE=false`, `AI_ENABLED=true`, `AI_PROVIDER=groq`, `AI_API_KEY` to a Groq API key, `AI_BASE_URL=https://api.groq.com/openai/v1`, and `AI_MODEL=openai/gpt-oss-120b`. Keep `RESTRICTED_PUBLIC_DEMO=true` for the public synthetic-data demonstration. The adapter refuses assessment generation without matching veterinarian-approved sources, and deterministic emergency screening remains independent. The optional `AI_CONNECTIVITY_PROBE_ON_STARTUP=true` sends one non-clinical synthetic prompt on each application start and logs only the provider/model and pass/fail category; leave it false outside an explicitly requested connectivity check. Groq Free plan inference is subject to account/model rate limits and has no production availability guarantee. Set Groq data controls before sending any non-synthetic user data. The Groq provider does not call OpenAI's embeddings endpoint; RAG uses lexical matching unless approved chunks already have usable embeddings.

Restart VetAssist with `.\start-vetassist.ps1`. The browser calls only the VetAssist API; Spring Boot reaches Ollama over Docker Desktop's `host.docker.internal` bridge. Ollama is not published by Compose. Add knowledge excerpts in the admin-reviewed knowledge-source workflow and have a verified veterinarian approve them; without reviewed sources, assessment requests intentionally do not call the model. If Ollama is stopped, slow, or returns invalid/unsafe output, the application keeps its independent emergency result and returns an explicit AI-unavailable response. Do not treat any model output as a diagnosis or prescription. The selected `qwen2.5:3b` model is intended for text; use an Ollama vision model only after separately validating image handling. Browser voice transcription depends on browser support and may use browser/vendor services.

On 2026-11-06, a direct local `qwen2.5:3b` request returned structured output, but the authenticated VetAssist browser assessment timed out during model startup and returned the safe `AI_PROVIDER_UNAVAILABLE` fallback. Live inference through the application is therefore unverified. This synthetic test does not establish clinical accuracy. Model quality and clinical usefulness remain unvalidated.

### Database backups and restores

With the Docker database running, make a custom-format backup:

```powershell
.\backup-vetassist.ps1
```

It creates a timestamped dump in `backups\`. Keep it encrypted and outside the source archive. Restore only for inspection into a new isolated database (the script never targets or drops the app's `vetassist` database):

```powershell
.\restore-vetassist.ps1 -BackupFile .\backups\vetassist-YYYYMMDD-HHMMSS.dump
```

The script asks for confirmation, creates a name like `vetassist_restore_...`, and reports that name for validation. This is an operator restore helper, not a scheduled backup service.

## PostgreSQL with Docker Compose

From the repository root:

```powershell
Copy-Item .env.example .env
notepad .env
```

Set nonempty, strong `DATABASE_PASSWORD` and `JWT_SECRET` values. `JWT_SECRET` must be at least 32 bytes. For a random Base64 value, run:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

Then start the stack:

```powershell
docker compose up --build
```

Open `http://localhost`. PostgreSQL data is stored in the `vetassist-data` volume. `docker compose down` preserves it. To bootstrap an administrator, set both `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 16 characters) before first startup. No demo accounts or sample farmers are seeded; use registration to create accounts. Never put production secrets in committed files.

## Environment variables

| Variable | Purpose |
| --- | --- |
| `DATABASE_URL` | JDBC URL for PostgreSQL; H2 is the local default |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Database credentials |
| `COMPOSE_PROJECT_NAME` | Compose namespace and database-volume prefix; keep stable between starts (default `vetassist-local`) |
| `FRONTEND_PORT` | Local website port (default `80`) |
| `JWT_SECRET` | HMAC signing key; required in the `prod` profile |
| `ACCESS_TOKEN_MINUTES` | JWT access token lifetime (default 15) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Optional first-run administrator bootstrap; both required together |
| `FRONTEND_URL` | Allowed browser origin for API CORS |
| `DEMO_MODE` | `true` shows clearly marked sample guidance/provider data; `false` disables these samples |
| `AI_ENABLED` | Enable the real provider adapter only with `DEMO_MODE=false` |
| `AI_PROVIDER` | `openai`, `groq`, or `ollama`; selection is server-side only |
| `AI_API_KEY` | Required provider credential when AI is enabled (`OPENAI_API_KEY` remains a supported legacy setting) |
| `AI_API_KEY`, `AI_MODEL`, `AI_BASE_URL` | Optional generic OpenAI-compatible provider settings (`OPENAI_*` remains supported for existing OpenAI setups) |
| `AI_CONNECTIVITY_PROBE_ON_STARTUP` | Optional one-shot non-clinical provider connectivity test; sends no health-assessment content |
| `OLLAMA_BASE_URL`, `OLLAMA_MODEL` | Optional local Ollama host endpoint/model (default qwen2.5:3b); no API key required |
| `OLLAMA_CONNECT_TIMEOUT_MS`, `OLLAMA_READ_TIMEOUT_MS` | Local provider connection and response timeouts |
| `MAPS_API_KEY` | Google Geocoding API key used to geocode practice addresses during veterinarian approval |
| `MAPS_DEFAULT_RADIUS_KM` | Default clinic search radius (default 50 km; requests may select 1–250 km) |
| `CLAMAV_HOST`, `CLAMAV_PORT`, `FILE_SCAN_REQUIRED` | Optional ClamAV stream scanner; required mode rejects uploads when scanning is unavailable |

Spring Boot does not load `.env` automatically outside Docker Compose. Set the variables in the shell process when running Maven directly.

## API overview

- `POST /api/auth/register/farmer`, `POST /api/auth/register/veterinarian`
- `POST /api/auth/login`, `POST /api/auth/refresh`, `POST /api/auth/logout`, `GET /api/auth/me`
- Authenticated farmer endpoints: `GET/POST /api/animals`, `PUT/DELETE /api/animals/{id}`
- Authenticated farmer endpoints: `POST/GET /api/health-assessments`, `GET/DELETE /api/health-assessments/{id}`
- `GET /api/vets/verified` and `/api/vets/nearby?lat=&lng=&radiusKm=` provide verified clinic discovery.
- `GET /api/emergency-events`, `POST /api/emergency-events/{id}/escalate` tracks and escalates the signed-in farmer's emergency events.
- `POST /api/consultations/{id}/prescriptions`, `GET /api/animals/{id}/medical-history`, and `GET /api/care-records` provide prescriptions and preventive-care records.

See [API_DOCUMENTATION.md](API_DOCUMENTATION.md), [SECURITY.md](SECURITY.md), and [AI_SAFETY.md](AI_SAFETY.md).

## Build and tests

```powershell
cd frontend; npm test; npm run build
cd ..\backend; mvn test
```

For browser acceptance tests against a running isolated stack: `cd frontend; npm ci; npx playwright install chromium`; set `$env:E2E_ADMIN_EMAIL`, `$env:E2E_ADMIN_PASSWORD`, and `$env:E2E_JWT_SECRET` to the disposable database admin and its JWT secret, then run `npm run test:e2e`. The test suite has no built-in admin credential or JWT secret. Reports are written to `frontend/reports/`.

RC1 baseline: backend 28 tests, frontend 1 unit test/build, and 3 Chromium Playwright scenarios. On `feature/production-completion` (2026-11-05), backend 29 tests, frontend 1 test/build, rebuilt Docker images, isolated PostgreSQL V1–V12 startup, and 3 Playwright scenarios passed. A fresh PostgreSQL database ran migrations V1–V12, and a custom-format dump restored successfully with matching user, animal, consultation, and migration counts. Browser coverage includes farmer/veterinarian/admin login and hard reload, expired-access refresh, two-tab refresh rotation, animal ownership, emergency escalation, consultations, persistent chat, prescription PDF, preventive reminders, admin verification and activation controls, and mobile layout. Exact reports and limitations are in [TESTING.md](TESTING.md) and [RELEASE_CANDIDATE_REPORT.md](RELEASE_CANDIDATE_REPORT.md). OpenAI tests use a simulated HTTP provider; no external provider credentials were configured. These counts are the recorded RC1 run; rerun the commands before relying on them after changing source.

## Still incomplete

The platform remains incomplete and must not be exposed as a production clinical service. Veterinarian credential review is manual and is not checked against a licensing authority. No reviewed knowledge sources are seeded; an OpenAI key and veterinarian approval are required for grounded semantic retrieval. Google geocoding requires a Maps key; discovery uses straight-line distance and does not provide live hours, road distances, or an embedded map. Actual WebRTC media quality depends on HTTPS, browser permissions, firewall/NAT, configured TURN, and real-device validation. Password recovery and email verification workflows are implemented, but SMTP delivery has not been tested with real credentials. SMS, deployment-time ClamAV configuration, comprehensive/paginated admin audit coverage, dependency CVE triage, and independent security/clinical reviews remain incomplete. See [DEPLOYMENT.md](DEPLOYMENT.md) and [docs/PRODUCTION_READINESS_REPORT.md](docs/PRODUCTION_READINESS_REPORT.md) before deployment.
# Production completion branch additions

This branch adds migration V13–V15 account verification/recovery, encrypted email outbox with SMTP retries and admin delivery status, PDF/TXT/text knowledge ingestion with veterinarian review and optional OpenAI embeddings, and admin-visible hashed security events. Configure SMTP through `MAIL_*`; production Compose requires it and enables email verification. Configure `OPENAI_API_KEY` and `EMBEDDING_MODEL` to enable semantic retrieval; without a key the app falls back to lexical retrieval. Actual SMTP or OpenAI embedding delivery has not been exercised here. See `docs/PRODUCTION_READINESS_REPORT.md` for the current test evidence and remaining blockers.

## Maintenance and clinical review

See [MAINTENANCE.md](MAINTENANCE.md), [CLINICAL_REVIEW_GUIDE.md](CLINICAL_REVIEW_GUIDE.md), [TROUBLESHOOTING.md](TROUBLESHOOTING.md) and [FINAL_RELEASE_REPORT.md](FINAL_RELEASE_REPORT.md). Restricted demonstration safeguards remain enabled. AI availability depends on server configuration, consent and approved sources.
