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