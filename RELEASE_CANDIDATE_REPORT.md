# VetAssist RC1 release report

Date: 2026-11-05
Scope: source review, automated regression, isolated Docker/PostgreSQL acceptance, clean migration, browser UI flows, backup/restore, and local Windows setup. This is a local demonstration release candidate, not approval for clinical or production use.

## Verified

- Backend: 28 tests passed across 9 classes; frontend: 1 unit test passed and production build succeeded.
- Playwright: 3 scenarios passed against the rebuilt Docker app (farmer, veterinarian, admin; reload and refresh; animals; assessment/emergency; consultations/chat; prescriptions/PDF; reminders; admin actions; mobile checks). Reports are in `frontend/reports/` and are generated output, excluded from source ZIP.
- Docker: frontend and backend images built. A fresh isolated `vetassist-local` Compose project is currently running at http://localhost with PostgreSQL 16 and API/database health UP. It uses a new `vetassist-local_vetassist-data` volume; the pre-existing `vetassist_vetassist-data` volume was not mounted, deleted, or modified.
- Fresh database: all 12 Flyway migrations through V12 succeeded. Database restart preserved data. Custom-format backup restored into a separate database with matching counts: 7 users, 6 animals, 2 consultations, 1 prescription, 0 notifications, 12 migrations.
- Ollama adapter unit tests cover endpoint/structured output, provider outage safety fallback, and refusal when reviewed sources are missing. With Ollama unavailable, the Docker app remained healthy; emergency assessment returned deterministic `EMERGENCY_RULES` in about 1 second, while ordinary AI assessment returned `RAG_SOURCES_UNAVAILABLE` when reviewed sources were absent.
- A focused source scan found no TODO/FIXME/coming-soon markers in runtime Java/JS source. Review-required credentials/configuration remains in environment templates; actual secrets are excluded from the archive.

## Local Windows setup

Requirements: Docker Desktop with Compose and a running WSL2 engine. Run from `C:\Users\hp\Downloads\VetAssist`:

```powershell
Set-Location -LiteralPath 'C:\Users\hp\Downloads\VetAssist'
.\start-vetassist.ps1
.\check-vetassist.ps1
```

Open http://localhost. The local ignored `.env` contains generated database/JWT/admin credentials; read it locally if the initial admin sign-in is needed. Never share or commit it. Stop without deleting database data:

```powershell
.\stop-vetassist.ps1
```

Optional Ollama: install Ollama separately, pull a model that fits available memory, start the Ollama service, then set `AI_ENABLED=true`, `AI_PROVIDER=ollama`, `OLLAMA_BASE_URL=http://host.docker.internal:11434/v1`, `OLLAMA_MODEL=<installed-model>`, and `DEMO_MODE=false` in the ignored local `.env`; restart with `.\start-vetassist.ps1`. No model was downloaded and no live inference was validated. On the current Docker engine, the container reported 7.596 GiB available; model suitability was not assessed.

Backup and safe isolated restore:

```powershell
.\backup-vetassist.ps1
.\restore-vetassist.ps1 -BackupFile .\backups\<backup-file>.dump
```

Restore creates a separate database; scripts do not remove the application volume.

## External integration status

| Integration | Verified state | Still needed |
| --- | --- | --- |
| OpenAI | Adapter, validation, simulated outage tests | Real API key, reviewed source corpus, live response test |
| Ollama | Adapter tests and safe unavailable-provider behavior | Install daemon/model and run inference/performance checks |
| Google geocoding | Adapter/failure behavior only | Maps Geocoding API key/billing and live clinic validation |
| STUN/TURN | Configuration/credential logic only | Live TURN server and two-network relay test |
| ClamAV | INSTREAM protocol test only | Running scanner, hostile-file tests, required mode |
| Email/SMS | No delivery adapter | Provider integration and live delivery tests |

## Limitations and risks

- No clinical validation or review of model behavior with a live provider was performed. AI is informational and not a diagnosis or treatment plan.
- No two-device WebRTC/audio/video session was performed. Permissions, network changes, reconnection, and TURN relay are unverified.
- No penetration test, full hostile-file corpus, broad SQL injection campaign, SBOM/dependency audit, or production-sized performance/index study was performed. Rate limiting is process-local.
- Email verification, password recovery, email and SMS delivery require adapters/providers. Live geocoding requires an API key. Live AI requires an OpenAI key or installed Ollama model and reviewed sources. Browser Chrome was supplied through installed Google Chrome because Playwright's bundled browser download was unavailable.
- No production deployment or public TLS certificate issuance was performed. Production DNS/domain, secret management, central logs/monitoring, off-host backup schedule, storage/retention policies, and operator procedures remain deployment work.
- Playwright acceptance used the application's DEMO_MODE for its UI journey. The separate no-Ollama Docker check verified only safe fallback, not real AI inference.

See [TESTING.md](TESTING.md), [DEPLOYMENT.md](DEPLOYMENT.md), and [SECURITY.md](SECURITY.md) for commands, security coverage, and deployment checklist. Treat this as a demonstrable RC1 QA build; do not use it for real clinical decisions or production records without the listed validations.

## Production-completion verification addendum — 2026-11-06

The earlier RC1 snapshot above predates migrations V13–V15. The following supersedes its test counts and current-container details:

- Backend: `mvn test` passed **38/38**. Frontend: **4/4** Vitest tests and production build passed. Playwright against the rebuilt isolated Docker application passed **3/3** scenarios after a test-selector correction.
- Rebuilt Docker backend/frontend. PostgreSQL 16 clean install ran Flyway V1–V15; API and database health checks passed. A PostgreSQL custom-format backup restored into another Postgres 16 container with matching `animal` count **6**; backend restart retained those rows.
- New implementation includes V13 account verification/recovery and encrypted retrying email outbox, V14 PDF/TXT knowledge ingestion and optional embeddings, and V15 hashed account identifiers for security events. These features are covered by backend/UI tests; live SMTP and embedding-provider credentials were not supplied.
- A configured local Ollama `qwen2.5:3b` model returned structured output to a direct OpenAI-compatible request with synthetic observation data. This does not prove a complete VetAssist authenticated inference path or clinical safety.
- NPM audit reported zero known vulnerabilities. Docker Scout was blocked because CLI login is unavailable. Trivy and OWASP Dependency-Check were run as best-effort scanners; their final results are recorded in the readiness matrix.
- The security scan found two HIGH apt-package findings in the first backend image. The runtime image now upgrades apt/libapt packages, and a Trivy OS-package scan of the final rebuilt backend image reported 0 HIGH/CRITICAL OS findings. The dependency scan still returns Java artifact CVE matches after updating Spring Boot to 3.5.16 and PDFBox to 3.0.8; those require advisory/CPE triage and are a release blocker. The Java package Trivy database was not downloaded, so the zero result is OS-package-only.
- Production Compose parsed using placeholder values. No deployment, TLS issuance, two-device WebRTC, live Maps/SMTP/ClamAV/TURN, penetration test, clinical validation, or legal review occurred.

The release remains **not production-ready**. The isolated Compose test stack and synthetic QA database were retained; no pre-existing database volume was reset or removed. No Git commit, push, or deployment was made.
## Production completion branch addendum — 2026-11-05

Work is on the local branch `feature/production-completion`; no commit was pushed and no public deployment was made. Changes include a server-side vision forwarding opt-in (off by default), image-not-analyzed result disclosures for unsupported/emergency paths, frontend CSP/Permissions-Policy headers, and backend container UID 10001. A source-based gap analysis and readiness matrix are in `docs/PRODUCTION_GAP_ANALYSIS.md` and `docs/PRODUCTION_READINESS_REPORT.md`.

Branch verification: backend 29 tests passed; frontend 1 test and production build passed; Docker backend/frontend builds passed; a fresh isolated Compose database migrated through V12 and API/database health returned UP; all 3 Playwright scenarios passed. Nginx syntax/header response and non-root backend startup were verified. Live external services, clinical validation, production readiness, and physical two-device WebRTC remain unverified as listed in the gap analysis.

## Current checkpoint verification — 2026-12-03

This section supersedes prior test counts and pending local-verification notes above.

- Backend: `mvn test` — **42 passed, 0 failed, 0 errors, 0 skipped**. Includes the 404 regression for removed call routes and clean H2 migration through V16.
- Frontend: `npm test -- --run` — **7 passed**; `npm run build` — **passed**. NPM full and production dependency audits reported **0 vulnerabilities** after upgrading React Router to 7.18.7.
- Docker: backend/frontend images rebuilt. An isolated Compose test stack runs PostgreSQL 16, backend and frontend; all report healthy. Fresh PostgreSQL ran migrations V1–V16 and `/api/health` reports API/database `UP`.
- Playwright: `npx playwright test e2e/release-candidate.pw.js` — **3 passed** on the rebuilt app at `http://localhost`. This covers farmer, veterinarian and admin UI journeys, registration/login/reload, farm/animal and medical history, English/Telugu submissions, emergency alert, discovery, consultation acceptance, persistent text chat, prescription PDF, preventive reminders, admin verification/suspend/reactivate, XSS-like input and mobile layout. Initial attempt timed out; focused retry and full rerun passed.
- Video calling was removed from the active product scope: UI/client API and backend signaling are disabled; calls routes are asserted to return 404. Historical V11 migration stays for existing schema compatibility.
- Authenticated VetAssist Ollama inference previously timed out and returned `AI_PROVIDER_UNAVAILABLE`; the browser AI flow ran in demo mode. No live AI/provider integration is claimed. OWASP Dependency-Check Java/CPE findings remain untriaged; Trivy coverage is OS-package-only. No public deployment, clinical/legal approval, independent penetration test, or live external-provider verification was performed.

The release remains **not production-ready**. Full current matrix: `docs/PRODUCTION_READINESS_REPORT.md`. The local stack/test volume is retained; no existing volume was deleted. No merge to `main` or public deployment was performed.
