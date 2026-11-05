# Release candidate verification

## Windows local utility scripts

The repository includes `start-vetassist.ps1` / `start-vetassist.bat`, `stop-vetassist.ps1`, `check-vetassist.ps1`, `backup-vetassist.ps1`, and `restore-vetassist.ps1`. On 2026-11-05, startup passed against an isolated QA project and a clean local project; check reported healthy containers/API/database; stop preserved the QA volume; backup and restore passed with matching table counts. Restore creates a new database and does not drop or replace the application database. The scripts do not install Docker, issue credentials, or download Ollama models.

## Ollama adapter checks

`OllamaRagAIServiceTest` (3 tests) checks OpenAI-compatible local endpoint selection, valid structured response mode, provider-outage fallback with preserved emergency severity, and refusal to call the provider when reviewed sources are absent. Simulated HTTP tests do not establish that an Ollama daemon/model is installed, fast, or clinically suitable. A Docker run configured with Ollama selected returned a rule-based emergency result in about 1 second while Ollama was not running; a non-emergency request with no approved knowledge returned `RAG_SOURCES_UNAVAILABLE` without contacting a model.

Verification date: 2026-11-05. Requirements: Docker Desktop, Node.js 20+, Java 21+, Maven 3.9+.

## Automated reports

- Backend: `cd backend; mvn test` — 28 tests across 9 classes, 0 failures/errors. Includes JWT expiry/refresh rotation/replay/logout/missing token, concurrent rotation, role and ownership denials, prescription permission and milk/meat withdrawal-period persistence, BCrypt/hash secrecy, CORS, authentication rate limiting, emergency detection and AI bypass, AI output validation/provider outage, Ollama endpoint/fallback guards, geocoding and TURN config, and scanner protocol.
- Frontend unit: `cd frontend; npm ci; npm test -- --run` — 1 test passed.
- Frontend build: `npm run build` — passed, with non-fatal React Router module-directive warnings.
- Chromium UI: `npm run test:e2e` — 3 tests passed against the rebuilt Docker application using installed Google Chrome through `PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH`. JUnit: `frontend/reports/playwright-junit.xml`; HTML: `frontend/reports/playwright-html/`. Covers farmer/vet/admin authentication and hard reload, refresh after access-token expiry, two-tab simultaneous refresh (one rotation), animal creation/ownership retrieval, animal timeline, English and Telugu intake, emergency warning/escalation, verified-provider empty state, consultation request/acceptance, chat persistence across SPA route remount, prescription PDF download and persisted milk/meat withdrawal periods, vaccination/deworming reminders, admin verification/suspension/reactivation, mobile layout/location denial, and inert XSS/SQL-like input.
- API/Docker: frontend and backend images built successfully; the isolated app used PostgreSQL 16, all health checks passed, and `/api/health` returned API/database UP. A separate clean local project also started at port 80 and applied 12 successful Flyway migrations through V12. The browser journey ran in DEMO_MODE; that verifies the UI disclosure/workflow, not live AI inference.
- PostgreSQL reliability: restarted the isolated QA database and verified API health and records remained available. A custom-format backup restored into a new isolated database with matching counts: 7 users, 6 animals, 2 consultations, 1 prescription, 0 notifications, and 12 successful migrations.

PowerShell browser setup:
```powershell
cd frontend
npm ci
npx playwright install chromium
$env:E2E_ADMIN_EMAIL='your-test-admin@example.test'
$env:E2E_ADMIN_PASSWORD='your-test-admin-password'
$env:E2E_JWT_SECRET='the-disposable-stack-JWT-secret'
npm run test:e2e
```
If the Playwright browser download is unavailable but Google Chrome is installed, set `$env:PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH='C:\Program Files\Google\Chrome\Application\chrome.exe'`. Use disposable accounts and a disposable database.

## Security coverage and limits

Negative checks covered cross-farmer animal/consultation access, non-admin admin API access, unverified-veterinarian acceptance, wrong veterinarian assignment, farmer prescription denial, expired/malformed JWT, refresh-token replay, CORS origin rejection, and login rate limits. Browser input checks verified XSS text stayed inert. These regression checks are not a penetration test.

Not verified: distributed rate limiting, suspension-driven session invalidation, a live malware scanner, hostile-file corpus, full SQL injection campaign, dependency/SBOM review, or security monitoring. A farmer was also denied access to the veterinarian-only verification-status endpoint. Hard reload was verified for farmer, veterinarian, and admin accounts against the rebuilt Docker stack; an expired access token also refreshed successfully, old rotated tokens and logged-out sessions were rejected, and two tabs completed one shared rotation. Refresh/access tokens are returned in JSON and held in `sessionStorage`; browser restart persistence is intentionally not guaranteed by this session-only policy. A temporary, one-use cross-tab rotation handoff is kept in `localStorage` for at most 30 seconds and keyed by the previous token hash. Rate limits are process-local.

## External integrations

| Service | State | Required for live validation |
| --- | --- | --- |
| OpenAI | Adapter/guards implemented; outage mocked; no real key test | `DEMO_MODE=false`, `AI_ENABLED=true`, `OPENAI_API_KEY`; veterinarian-approved sources |
| Google geocoding | Adapter/failure tested; no key; no geocoded clinics in browser run | Enable Geocoding API/billing and configure `MAPS_API_KEY` |
| STUN/TURN | Configuration/credential logic tested; no live relay | Coturn REST secret matching `TURN_SHARED_SECRET`; configure `TURN_URL` |
| ClamAV | INSTREAM protocol tested; no daemon configured | Set `CLAMAV_HOST`/port; set `FILE_SCAN_REQUIRED=true` |
| Email | No sending adapter | Implement/configure before verification and password reset |
| SMS | No sending adapter | Implement/configure before SMS reminders |

AI/geocoder outages have safe status behavior; required scanner mode fails closed. Emergency escalation works independently from AI. Reminders remain in-app.

## Calling and reliability

Backend tests cover call authorization/signaling state and TURN configuration, but no two physical devices were used. Camera/microphone permissions across OSes, network change, ICE reconnection under packet loss, and actual TURN relay remain unverified. Atomic consultation acceptance has an integration regression test; concurrent chat writes and duplicate reminder generation under multi-instance load were not stress tested. A clean PostgreSQL 16 database applied all 12 Flyway migrations through V12. A custom-format dump restored into a separate disposable database with matching counts: 7 users, 6 animals, 2 consultations, 1 prescription, 0 notifications, and 12 successful migrations. This ad-hoc exercise is not a scheduled backup certification or latency/index review against production-sized data.

Playwright failure traces/screenshots/videos are written under `frontend/test-results`; reports under `frontend/reports`. Exclude generated output from source archives.