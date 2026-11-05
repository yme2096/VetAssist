# Deployment notes

## Windows 11 local execution

Use Docker Desktop, then copy `.env.example` to `.env`, set a unique database password and random JWT secret of at least 32 characters, and run `.\start-vetassist.ps1` from PowerShell. The example project namespace is `vetassist-local`; keep `COMPOSE_PROJECT_NAME` stable to use its named data volume. The script checks Docker Engine, required settings, Compose parsing, port 80, and the health of PostgreSQL/backend/frontend; the local URL is `http://localhost`. `.\stop-vetassist.ps1` uses Compose stop and preserves the named PostgreSQL data volume. `.\check-vetassist.ps1` prints health/config presence without printing secret values. `.\backup-vetassist.ps1` writes a custom-format PostgreSQL dump under `backups`; `.\restore-vetassist.ps1 -BackupFile <dump>` creates a separate `vetassist_restore_...` database and never drops/replaces the application database. Scripts and restore behavior were exercised in an isolated QA project.

## Optional local Ollama

Install Ollama from its official Windows installer, then explicitly download `qwen2.5:3b` with `ollama pull qwen2.5:3b`. Set `AI_ENABLED=true`, `AI_PROVIDER=ollama`, `DEMO_MODE=false`, `OLLAMA_BASE_URL=http://host.docker.internal:11434`, and `OLLAMA_MODEL=qwen2.5:3b`. Restart the app. Verify host-side `http://localhost:11434/api/tags`, add and approve reviewed knowledge sources, and submit a non-clinical test assessment before considering use. This repository does not start Ollama, expose its port, or download models automatically. No live Ollama test was performed for this release. If unavailable, AI guidance returns its explicit safe fallback while deterministic emergency escalation remains available. Keep external AI/Maps/TURN/ClamAV/email/SMS variables unset unless their services are configured.

This repository can be run locally with Docker Compose. The local stack is not a production deployment: it binds the frontend to plain HTTP on port 80 and has no external secret manager, scheduled backup/restore plan, monitoring, or independent security review. Do not expose it to the public internet as-is.

Copy `.env.example` to `.env`, then set strong, unique `DATABASE_PASSWORD` and `JWT_SECRET` values. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 16 characters) to create the first administrator. Start with `docker compose up --build`; PostgreSQL runs Flyway migrations on startup and retains data in the named volume. `docker compose down` leaves the volume intact; `docker compose down -v` deletes it.

## Optional service configuration

- **AI:** Set `DEMO_MODE=false`, `AI_ENABLED=true`, and `OPENAI_API_KEY`. Optionally set `OPENAI_MODEL` and `OPENAI_BASE_URL`. Enable only after administrators add source text that an active, verified veterinarian has reviewed. The provider has not been exercised against a live key in this environment.
- **Clinic geocoding:** Set `MAPS_API_KEY` and enable Google Geocoding API with billing/quotas as appropriate. New approved practice addresses are geocoded; failures do not block credential review, but clinics without coordinates cannot appear in radius search. Distances are straight-line estimates.
- **WebRTC relay:** Set `TURN_URL` and a 32+ character `TURN_SHARED_SECRET` configured to match coturn's REST authentication secret. The backend issues one-hour temporary TURN credentials to authenticated consultation participants. STUN-only calls may fail behind restrictive NAT/firewalls. Serve the app over HTTPS outside localhost so browsers can grant camera and microphone access.
- **Email/SMS:** No delivery adapter is implemented. Password recovery, email verification, and reminder messages by SMS/email are not available; reminders are in-app only.
- **Credential scanning:** The API supports ClamAV's `zINSTREAM` protocol. Set `CLAMAV_HOST` and `CLAMAV_PORT`; set `FILE_SCAN_REQUIRED=true` to fail closed if the scanner is not configured or unavailable. Compose does not start ClamAV automatically, so provide and monitor your own scanner before public uploads.

## Current security and operational gaps

Authentication uses BCrypt, short-lived access tokens, rotated/revocable refresh sessions, role checks, and an in-process IP request window for login, registration, and refresh endpoints. The rate limiter is per application instance and is not a substitute for gateway/WAF rate limits. Password recovery and email verification are absent. Audit coverage includes veterinarian decisions and account activation/suspension; it is not a complete audit trail for all data access or changes. Credential approval is manual and does not query licensing authorities. No production threat model, penetration test, clinical validation, public TLS issuance, scheduled backup/restore plan, or service-level monitoring has been completed. RC1 exercised a clean V1–V12 migration and restored a PostgreSQL custom-format backup into an isolated database with matching table counts; this is an ad-hoc QA exercise, not an operational backup service. See [RELEASE_CANDIDATE_REPORT.md](RELEASE_CANDIDATE_REPORT.md).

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

Before public deployment, also set strong unique `DATABASE_PASSWORD` and `JWT_SECRET` in a protected environment file/secret manager; set a bootstrap admin secret only for first deployment and remove it after successful bootstrap; configure `MAPS_API_KEY`, `OPENAI_API_KEY`, TURN and ClamAV only when those services are actually provisioned. Configure gateway-level rate limiting, centralized log shipping, alerting, encrypted off-host PostgreSQL backups and a tested restore schedule. Compose health checks verify API and frontend liveness, not external dependencies or readiness for clinical use. Do not reuse the local QA database.

This is a deployment template, not a production certification. The public domain, ACME certificate issuance, managed secrets, external monitoring/log aggregation, ClamAV, TURN, backups, and real provider credentials were not provisioned or verified here. Email and SMS delivery adapters are not implemented. See [TESTING.md](TESTING.md) and [SECURITY.md](SECURITY.md).

## RC1 production deployment checklist

- [ ] Configure DNS and verify public HTTPS/ACME renewal with the production Compose overlay.
- [ ] Provide production-only database credentials, a random 32+ byte JWT secret, and a controlled initial admin credential through a secret manager or protected environment file.
- [ ] Keep `DEMO_MODE=false`; enable AI only after live provider credentials, reviewed knowledge sources, and privacy terms are approved.
- [ ] Configure and validate Maps/geocoding, TURN relay, and ClamAV services before enabling their workflows; do not report adapter tests as live integration tests.
- [ ] Establish encrypted off-host PostgreSQL backups, retention, restore drills, and recovery ownership.
- [ ] Configure gateway rate limits, centralized logs, alerting, persistent credential storage, upload limits, and security monitoring.
- [ ] Complete independent security and clinical review, legal/privacy review, and real-device call testing before processing real animal or farmer records.
- [ ] Re-run database migrations, backend/frontend/browser tests, and health checks against the deployment candidate; retain the reports and deployment image identifiers.
