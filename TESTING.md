# Current execution record — 2026-12-03

## Assessment experience update — 2026-12-03

- Backend: `mvn test -q` — **56 tests passed**, 0 failures/errors/skips.
- Frontend: `npm test -- --run` — **9 passed in 5 files**; `npm run build` passed.
- Browser: `PUBLIC_DEMO_URL=http://localhost:5173 npx playwright test --config=playwright.public-demo.config.js` against the rebuilt Docker app — **2 passed**. The journey exercised English and Telugu, emergency and non-emergency reports, immediate trigger evidence, emergency escalation, and the optional-guidance status. It confirmed `AI_NOT_CONFIGURED` and no AI explanation in restricted demo mode.
- Docker: backend and frontend rebuilt and healthy; PostgreSQL volume preserved. The browser journey confirmed API and database health and persisted farmer/animal data.
- Provider status: this is not evidence of live inference. Demo mode and AI-disabled configuration are intentional; no OpenAI/Ollama request was made. No approved production knowledge or live provider credential was used.

- Backend: `mvn test` — **42 passed**, 0 failures/errors/skips.
- Frontend: `npm test -- --run` — **7 passed in 4 files**; `npm run build` passed.
- Dependency audit: `npm audit --audit-level=high` and `npm audit --omit=dev --audit-level=high` — **0 vulnerabilities**.
- Browser: `npx playwright test e2e/release-candidate.pw.js` against the rebuilt Docker app — **3 passed**. Playwright Chromium was installed locally. One initial run timed out during a farmer re-login; focused and full reruns passed. Generated reports are in ignored `frontend/reports/` and `frontend/test-results/`.
- Docker: backend/frontend images rebuilt; isolated PostgreSQL 16/API/frontend stack healthy. Clean database migrated V1–V16. `http://localhost/api/health` returned API/database UP.
- AI: authenticated Docker Ollama flow previously failed with `AI_PROVIDER_UNAVAILABLE` during model startup. The successful Playwright assessment path is in demo mode; it is not live-provider proof.
- Security scan limits: NPM is clean. OWASP Dependency-Check Java/CPE matches remain untriaged. Trivy result covers Ubuntu OS packages only, not Java dependencies. No penetration test or independent review was performed.

See `docs/PRODUCTION_READINESS_REPORT.md` for the current readiness matrix and external-service limitations.

# Release candidate verification

## Windows local utility scripts

The repository includes `start-vetassist.ps1` / `start-vetassist.bat`, `stop-vetassist.ps1`, `check-vetassist.ps1`, `backup-vetassist.ps1`, and `restore-vetassist.ps1`. On 2026-11-05, startup passed against an isolated QA project and a clean local project; check reported healthy containers/API/database; stop preserved the QA volume; backup and restore passed with matching table counts. Restore creates a new database and does not drop or replace the application database. The scripts do not install Docker, issue credentials, or download Ollama models.

## Ollama adapter checks

`OllamaRagAIServiceTest` (3 tests) checks OpenAI-compatible local endpoint selection, valid structured response mode, provider-outage fallback with preserved emergency severity, and refusal to call the provider when reviewed sources are absent. Simulated HTTP tests do not establish that an Ollama daemon/model is installed, fast, or clinically suitable. A Docker run configured with Ollama selected returned a rule-based emergency result in about 1 second while Ollama was not running; a non-emergency request with no approved knowledge returned `RAG_SOURCES_UNAVAILABLE` without contacting a model.

Verification date: 2026-11-05. Requirements: Docker Desktop, Node.js 20+, Java 21+, Maven 3.9+.

## Automated reports

- Backend: `cd backend; mvn test` — 29 tests across 9 classes, 0 failures/errors. Includes JWT expiry/refresh rotation/replay/logout/missing token, concurrent rotation, role and ownership denials, prescription permission and milk/meat withdrawal-period persistence, BCrypt/hash secrecy, CORS, authentication rate limiting, emergency detection and AI bypass, AI output validation/provider outage, Ollama endpoint/fallback guards, model vision opt-in and emergency image bypass, geocoding and TURN config, and scanner protocol.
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
| ClamAV | INSTREAM protocol tested; no daemon configured | Set `CLAMAV_HOST`/port; set `FILE_SCAN_REQUIRED=true` |
| Email | SMTP delivery adapter/outbox with retry, encryption and admin status implemented; unit-tested only | Configure provider SMTP credentials and verify delivery, bounce handling and domain authentication |
| SMS | No sending adapter | Implement/configure before SMS reminders |

AI/geocoder outages have safe status behavior; required scanner mode fails closed. Emergency escalation works independently from AI. Reminders remain in-app.

## Calling scope and reliability

Audio/video calling is excluded from this release. The frontend call component and client API were removed; backend call controllers/services and TURN support were removed. An integration regression verifies that authenticated call-start and signaling URLs return HTTP 404. Migration V11 remains unchanged and its legacy tables are unused. Atomic consultation acceptance has an integration regression test; concurrent chat writes and duplicate reminder generation under multi-instance load were not stress tested. The clean H2 integration suite applies migrations V1–V16. Earlier PostgreSQL backup/restore evidence is documented in the readiness report; that exercise is not a scheduled backup certification or latency/index review against production-sized data.

Playwright failure traces/screenshots/videos are written under `frontend/test-results`; reports under `frontend/reports`. Exclude generated output from source archives.

## Branch hardening checks

See **Latest branch verification** below for the final 2026-12-03 run, which supersedes older counts and pending build notes above.
# Latest branch verification (2026-12-03)

Latest observed commands and results on `feature/production-completion`:

```powershell
Set-Location C:\Users\hp\Downloads\VetAssist\backend
mvn test
# 42 tests, 0 failures, 0 errors, 0 skipped (call signaling was removed from active scope)

Set-Location ..\frontend
npm test -- --run
# 7 tests passed across 4 files
npm run build
# Vite production build passed (non-fatal React Router bundler warnings)
```

The 2026-12-03 current `mvn test`, Vitest and Vite build results are listed above. The Docker browser suite from 2026-11-06 passed 3/3 before the 2026-12-03 removal of video-calling UI/API. The browser suite must be rerun against a rebuilt image before treating it as current build verification. The dedicated actual Ollama journey separately reached the assessment API but received `AI_PROVIDER_UNAVAILABLE`; Ollama logs show the qwen2.5:3b server cancelled cold model loading at the four-minute provider limit. This is not successful live inference evidence. Inspect `frontend/reports/` and `frontend/test-results/` for run artifacts if retained; these generated reports are not source-controlled artifacts.

The 2026-11-06 isolated Docker project applied PostgreSQL migrations V1–V16 and reported all three containers healthy; `/api/health` returned API/database UP. The 2026-12-03 clean H2 integration run also applied V1–V16. Prior backup/restore evidence is documented in the readiness report; no existing volume was reset or removed during this continuation.

`npm audit --audit-level=high` and `npm audit --omit=dev --audit-level=high` each returned 0 vulnerabilities. Container/Maven dependency scan outcomes must be interpreted from the latest readiness report; scanners do not replace a penetration test.

No automated test proves clinical correctness or real external provider delivery. Video calling is intentionally excluded.
# Live Ollama browser verification

The ordinary Playwright release-candidate journey uses the explicitly labeled demo provider; it does not verify a live model. To test the authenticated Ollama integration, first start a disposable Compose project with `DEMO_MODE=false`, `AI_ENABLED=true`, `AI_PROVIDER=ollama`, an installed model, and a dedicated frontend port. Keep `OLLAMA_READ_TIMEOUT_MS` below the frontend Nginx API `proxy_read_timeout` (configured at 270 seconds). With local admin credentials loaded only into the shell, run:

```powershell
$env:E2E_ADMIN_EMAIL = "<disposable stack admin email>"
$env:E2E_ADMIN_PASSWORD = "<disposable stack admin password>"
$env:PLAYWRIGHT_BASE_URL = "http://localhost:18086"
npx playwright test e2e/real-ollama.pw.js --project=chromium
```

This test creates synthetic farmer/veterinarian accounts and a test source that a synthetic vet account approves; that approval is workflow evidence, not clinical validation. When the provider is available it asserts `OLLAMA_RAG`, source attribution and persistence, then confirms the emergency rules return without waiting for the model. In the latest run it failed at the inference assertion because Ollama timed out during cold model startup; emergency assertions later in the same test therefore did not execute in that run. Run against a new test database only. Never include production animal data in provider test prompts.

## Offline and recovery regression

Run mvn test in backend and npm test -- --run followed by npm run build in frontend. Offline protocol unit tests use synthetic records only. Test a real approved protocol only after documented veterinary review. The isolated PostgreSQL restore exercise is described in MAINTENANCE.md and FINAL_RELEASE_REPORT.md.

### Conversation escalation regression (2026-12-29)

A reported farmer conversation repeatedly returned feeding/drinking/movement labels even after inability to stand and a report of death. The shared bilingual screening corpus now covers the exact farmer wording, additional standing difficulties, explicit current death reports, negation and historical/hypothetical examples. The authenticated guest-to-farmer integration test now sends the full five-turn sequence, verifies emergency escalation on inability to stand (independent of provider/consent), sticky emergency status, an unconfirmed and compassionate death acknowledgment, cleared clarification questions, and persisted case history on reopen. Routine non-grounded responses now give contact coordination and a next step rather than merely listing observation categories. The UI exposes direct contact, separates reported death from confirmed death, and hides recovery/optional treatment controls for the report.

These are engineering safeguards, not clinical validation. A reported death is not a confirmed diagnosis or automatically marked recovery/resolution. No clinical protocols or medicine recommendations are published or approved by these changes. The local test workspace used Eclipse's Java 21 compiler and Byte Buddy's startup agent because it has the Java runtime but not the javac executable; the repository Maven configuration is unchanged.
