# Deployment notes

## Current public restricted demo

The restricted demo is at <https://vetassist-rc-web.onrender.com>. The API is available through same-origin `/api`; live health reported both API and Neon PostgreSQL 16 UP. Render web/API services and Neon database use free plans. The public browser suite passed against the actual HTTPS URL. This is not a production or clinically approved service. AI is disabled, SMTP and ClamAV are not configured, and no verified doctor or admin account was seeded.

To create the first admin, set `ADMIN_EMAIL` and a strong `ADMIN_PASSWORD` (at least 16 characters) only in the Render backend service's protected environment settings and redeploy. After the first account is bootstrapped, remove both variables and redeploy. Never store the password in source control, issues, or these docs.

## Restricted hosted demonstration status

For the public demonstration path, deploy only the `feature/production-completion` branch and set `RESTRICTED_PUBLIC_DEMO=true`, `DEMO_MODE=true`, `AI_ENABLED=false`, `AI_VISION_ENABLED=false`, `FILE_SCAN_REQUIRED=true`, and `REQUIRE_EMAIL_VERIFICATION=false` until a real SMTP provider is configured. The UI and registration API require acknowledgement that only synthetic data is used. AI output is disabled; local Ollama inference did not pass authenticated live-provider verification. No clinical service or approved veterinarian directory is implied.

Credential uploads must remain unavailable until a reachable ClamAV service is configured; with `FILE_SCAN_REQUIRED=true`, uploads fail closed. Email-dependent recovery/verification cannot be considered operational without SMTP. Do not seed real veterinarian phone numbers, medical records, or admin credentials into a public demo. Configure admin bootstrap values only as protected hosting secrets, use a password of at least 16 characters, and rotate/remove bootstrap values after account creation. Use synthetic accounts and test contact information only.

The hosted demo uses a separately provisioned PostgreSQL 16 Neon project; it is separate from the local QA volume and unrelated projects. Neon free capacity can suspend or throttle database access when quotas are exhausted, and it is not a production backup/recovery plan. Render free web services can sleep and have limited memory/CPU. These free-tier constraints affect cold-start response time and availability. Current deployment state is tracked in `docs/FINAL_COMPLETION_TRACKER.md`; no public deployment is verified until the HTTPS browser check is recorded there.

## Windows 11 local execution

Use Docker Desktop, then copy `.env.example` to `.env`, set a unique database password and random JWT secret of at least 32 characters, and run `.\start-vetassist.ps1` from PowerShell. The example project namespace is `vetassist-local`; keep `COMPOSE_PROJECT_NAME` stable to use its named data volume. The script checks Docker Engine, required settings, Compose parsing, port 80, and the health of PostgreSQL/backend/frontend; the local URL is `http://localhost`. `.\stop-vetassist.ps1` uses Compose stop and preserves the named PostgreSQL data volume. `.\check-vetassist.ps1` prints health/config presence without printing secret values. `.\backup-vetassist.ps1` writes a custom-format PostgreSQL dump under `backups`; `.\restore-vetassist.ps1 -BackupFile <dump>` creates a separate `vetassist_restore_...` database and never drops/replaces the application database. Scripts and restore behavior were exercised in an isolated QA project.

## Optional local Ollama

Install Ollama from its official Windows installer, then explicitly download `qwen2.5:3b` with `ollama pull qwen2.5:3b`. Set `AI_ENABLED=true`, `AI_PROVIDER=ollama`, `DEMO_MODE=false`, `OLLAMA_BASE_URL=http://host.docker.internal:11434`, and `OLLAMA_MODEL=qwen2.5:3b`. Restart the app. Verify host-side `http://localhost:11434/api/tags`, add and approve reviewed knowledge sources, and submit a synthetic test assessment before use. This repository does not start Ollama, expose its port, or download models automatically. This environment downloaded the model and verified a direct OpenAI-compatible structured inference request; inference through the VetAssist assessment API was not verified, and clinical quality was not assessed. If unavailable, AI guidance returns its explicit safe fallback while deterministic emergency escalation remains available. Image upload is not forwarded to a model unless `AI_VISION_ENABLED=true`; only enable it after confirming the exact provider/model supports vision. The default is false, including for the default Ollama text model. Keep external AI/Maps/TURN/ClamAV/email/SMS variables unset unless their services are configured.

This repository can be run locally with Docker Compose. The local stack is not a production deployment: it binds the frontend to plain HTTP on port 80 and has no external secret manager, scheduled backup/restore plan, monitoring, or independent security review. Do not expose it to the public internet as-is.

Copy `.env.example` to `.env`, then set strong, unique `DATABASE_PASSWORD` and `JWT_SECRET` values. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 16 characters) to create the first administrator. Start with `docker compose up --build`; PostgreSQL runs Flyway migrations on startup and retains data in the named volume. `docker compose down` leaves the volume intact; `docker compose down -v` deletes it.

## Optional service configuration

- **AI:** Set `DEMO_MODE=false`, `AI_ENABLED=true`, and `OPENAI_API_KEY`. Optionally set `OPENAI_MODEL` and `OPENAI_BASE_URL`. Enable only after administrators add source text that an active, verified veterinarian has reviewed. The provider has not been exercised against a live key in this environment.
- **Clinic geocoding:** Set `MAPS_API_KEY` and enable Google Geocoding API with billing/quotas as appropriate. New approved practice addresses are geocoded; failures do not block credential review, but clinics without coordinates cannot appear in radius search. Distances are straight-line estimates.
- **Email/SMS:** SMTP delivery is configurable through `MAIL_*`. Password reset and email verification use database tokens and a retrying encrypted outbox; no SMS adapter or outbound reminder email is implemented. A real SMTP send was not tested because credentials were not provided.
- **Credential scanning:** The API supports ClamAV's `zINSTREAM` protocol. Set `CLAMAV_HOST` and `CLAMAV_PORT`; set `FILE_SCAN_REQUIRED=true` to fail closed if the scanner is not configured or unavailable. Compose does not start ClamAV automatically, so provide and monitor your own scanner before public uploads.

## Current security and operational gaps

Authentication uses BCrypt, short-lived access tokens, rotated/revocable refresh sessions, role checks, one-use verification/recovery tokens, and an in-process IP request window for authentication endpoints. Rate limits are per application instance and need gateway/WAF limits for production. Admin security events record only selected failed authentication/action events and are not a complete or tamper-evident audit trail. Credential approval is manual and does not query licensing authorities. No production threat model, penetration test, clinical validation, public TLS issuance, scheduled backup/restore plan, or service-level monitoring has been completed. On 2026-11-06, a clean isolated PostgreSQL 16 install applied V1–V15, and an ad-hoc custom-format backup restored into a separate PostgreSQL 16 container with matching animal counts; this is not an operational backup service. See [docs/PRODUCTION_READINESS_REPORT.md](docs/PRODUCTION_READINESS_REPORT.md).

See [AI_SAFETY.md](AI_SAFETY.md), [SECURITY.md](SECURITY.md), and [TESTING.md](TESTING.md). Never commit `.env` or put production keys in container images.

## Local PostgreSQL backup and restore

The Compose database stores data in the `vetassist-data` volume. For a logical backup, run `docker compose exec -T db pg_dump -U vetassist -d vetassist -Fc > vetassist-backup.dump` from PowerShell after configuring `DATABASE_USERNAME=vetassist`; if you use another username, substitute it. Keep the dump encrypted and outside the source archive. Restore only into a stopped or intentionally disposable target: `docker compose exec -T db pg_restore -U vetassist -d vetassist --clean --if-exists < vetassist-backup.dump`. Validate restoration by checking Flyway migration history and a representative account/animal record. These commands are operator guidance; a scheduled and monitored backup/restore process has not been deployed or tested.

## Local stack readiness

For a local-only run, copy `.env.example` to `.env`, set a database password and a random JWT secret, then run `docker compose up -d --build`. Check `docker compose ps`, `docker compose logs --tail=100 backend`, `Invoke-WebRequest http://localhost`, and `Invoke-WebRequest http://localhost/api/health`. The current stack uses plain HTTP and does not include production TLS, a secrets manager, centralized logs, alerts, or a tested disaster recovery plan. Use HTTPS and a managed PostgreSQL service for a real deployment.


## Release-candidate production edge configuration

A starter production override is provided in `docker-compose.prod.yml` with `Caddyfile`. Configure DNS A/AAAA records for `DOMAIN` to the host, open inbound TCP 80/443 and UDP 443, and set `DOMAIN` and `ACME_EMAIL`. The override removes direct frontend port publishing, sets production frontend origin, disables demo guidance, and requires ClamAV for credential uploads. Caddy obtains/renews certificates and keeps state in named volumes. Validate with:

```powershell
$env:DOMAIN='vetassist.example.org'
$env:ACME_EMAIL='operations@example.org'
docker compose -f docker-compose.yml -f docker-compose.prod.yml config
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.yml -f docker-compose.prod.yml ps
```

Before public deployment, also set strong unique `DATABASE_PASSWORD` and `JWT_SECRET` in a protected environment file/secret manager; set a bootstrap admin secret only for first deployment and remove it after successful bootstrap; configure `MAPS_API_KEY`, `OPENAI_API_KEY`, and ClamAV only when those services are actually provisioned. Configure gateway-level rate limiting, centralized log shipping, alerting, encrypted off-host PostgreSQL backups and a tested restore schedule. Compose health checks verify API and frontend liveness, not external dependencies or readiness for clinical use. Do not reuse the local QA database.

This is a deployment template, not a production certification. The public domain, ACME certificate issuance, managed secrets, external monitoring/log aggregation, ClamAV, backups, and real provider credentials were not provisioned or verified here. SMTP is implemented but not live-tested; SMS delivery is not implemented. Audio/video calls are intentionally excluded and their endpoints are removed. Dependency analysis found unresolved CVE matches; see [docs/PRODUCTION_READINESS_REPORT.md](docs/PRODUCTION_READINESS_REPORT.md). See also [TESTING.md](TESTING.md) and [SECURITY.md](SECURITY.md).

## RC1 production deployment checklist

- [ ] Configure DNS and verify public HTTPS/ACME renewal with the production Compose overlay.
- [ ] Provide production-only database credentials, a random 32+ byte JWT secret, and a controlled initial admin credential through a secret manager or protected environment file.
- [ ] Keep `DEMO_MODE=false`; enable AI only after live provider credentials, reviewed knowledge sources, and privacy terms are approved.
- [ ] Configure and validate Maps/geocoding and ClamAV services before enabling their workflows; do not report adapter tests as live integration tests.
- [ ] Establish encrypted off-host PostgreSQL backups, retention, restore drills, and recovery ownership.
- [ ] Configure gateway rate limits, centralized logs, alerting, persistent credential storage, upload limits, and security monitoring.
- [ ] Complete independent security and clinical review, legal/privacy review, and real-device call testing before processing real animal or farmer records.
- [ ] Re-run database migrations, backend/frontend/browser tests, and health checks against the deployment candidate; retain the reports and deployment image identifiers.


## Production completion branch hardening

The backend image now runs with numeric UID/GID 10001. The frontend nginx container emits CSP and a same-origin camera/microphone/geolocation Permissions-Policy; Caddy adds HSTS on the TLS edge. `AI_VISION_ENABLED` defaults false and is passed only to the backend. Set it true only after independently verifying the configured model supports vision and obtaining consent for external image transfer. Local Docker builds and isolated health checks passed. NPM audit reported zero vulnerabilities, but OWASP Dependency-Check returned unresolved Java dependency CVE matches. The final backend-image Trivy OS scan result is recorded in `docs/PRODUCTION_READINESS_REPORT.md`; none of these checks are a penetration test.
# Account email configuration

Production Compose requires `MAIL_HOST`, `MAIL_USERNAME`, and `MAIL_PASSWORD` and forces `REQUIRE_EMAIL_VERIFICATION=true`. Configure SMTP TLS settings using `MAIL_PORT`, `MAIL_SMTP_AUTH`, and `MAIL_STARTTLS`. Password reset and verification messages are queued in PostgreSQL, encrypted with AES-GCM using a key derived from `JWT_SECRET`, retried with bounded exponential backoff, then moved to `DEAD` after eight failures. Admins can inspect status and retry dead letters without seeing message bodies. Rotate JWT secret only with a coordinated plan: queued messages encrypted under the old value cannot be decrypted after rotation. There is no bounce webhook or provider delivery receipt.

SMTP sending was not verified without provider credentials. `SENT` means the SMTP client accepted the send request; it does not prove inbox delivery.
