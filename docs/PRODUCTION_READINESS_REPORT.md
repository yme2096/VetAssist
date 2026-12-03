# VetAssist production readiness report

## Live restricted demonstration (2026-12-03)

Public URL: https://vetassist-rc-web.onrender.com. React/Nginx, Spring Boot API, and a separate Neon PostgreSQL 16 project are deployed on free plans. The HTTPS homepage and deep registration route returned HTTP 200; same-origin API health returned HTTP 200 with database UP. The public Playwright suite passed 2/2 for synthetic-consent rejection, farmer registration/login, farm/animal persistence after reload, Telugu demo guidance, and independent emergency escalation.

This is restricted demonstration only. AI is disabled because authenticated live Ollama inference failed response validation and no hosted inference credential was supplied. Demo fallback is labelled. Credential uploads fail closed because ClamAV is not configured. SMTP is not configured, so verification/recovery delivery is unavailable. No admin, verified veterinarian, real contact, or clinical data is seeded. Free hosting may sleep or exhaust quota. The app is not production-ready; Java Dependency-Check findings, independent security review, clinical/legal/privacy approvals, hosted backup/restore, and live external integrations remain unresolved.

Assessment date: 2026-12-03. Branch: `feature/production-completion`. This report records the current local test run. It does not claim public deployment, clinical approval, or legal approval.

## Readiness matrix

| Area | Status | Evidence | Remaining gap |
|---|---|---|---|
| Authentication and account recovery | Locally tested; email-provider dependent | Backend suite passed 42/42; browser journey registered/logged in farmer, veterinarian and admin and verified hard reload/refresh | No live email send, MFA, production key rotation, or external mailbox verification |
| Farms, animals and medical history | Locally verified | Browser journey created a farm and animal, exercised the medical timeline, and saved assessment/prescription records | Limited profile/paging and privacy-retention operations |
| Veterinarian registration and admin review | Locally verified | Browser credential upload, admin approval, veterinarian login/acceptance and administrator account suspension/reactivation passed | No official registry validation; ClamAV daemon not configured/live-tested |
| AI and reviewed knowledge | **Not accepted for live inference** | Adapter/output validation/fallback unit tests pass; Playwright used explicit demo mode. An authenticated Docker Ollama assessment previously timed out with `AI_PROVIDER_UNAVAILABLE` while the model loaded | No live authenticated inference accepted; no live OpenAI key; no clinical validation or retrieval-quality review |
| Emergency detection | Locally verified; clinically unvalidated | Emergency detector and assessment tests pass; browser displayed the alert and urgent-contact request without waiting for AI | No emergency dispatch/helpline integration; rule recall and response are not guaranteed |
| Veterinarian discovery | Locally exercised | Browser journey submitted geolocation and exercised directory response; controller/geocoding tests pass | Maps API not configured; not an independent validation of registration, licence or location accuracy |
| Consultations, chat, prescriptions and reminders | Locally verified for text workflows | Browser request/accept/message persistence/PDF download/vaccine and deworming scheduling passed; backend tests pass | Chat uses polling; reminder delivery is local/in-process; no multi-instance scheduler proof |
| Audio/video calls | Explicitly excluded and disabled | UI and client call API removed; backend signaling routes return 404 in integration regression test; original V11 migration retained unchanged | Legacy V11 tables remain unused in databases migrated before this release |
| Administration, analytics and audit | Partially verified | Browser credential review and account activation state passed; security-event/outbox authorization has backend coverage | Analytics/event coverage incomplete; audit is not tamper-evident; monitoring not centrally configured |
| Email delivery | Adapter/outbox locally tested; provider unverified | Backend tests cover retry/dead-letter behavior; admin view/API exists | No SMTP credentials, actual delivery, bounce handling or SLA verification |
| PostgreSQL and migrations | Fresh local install verified | Isolated PostgreSQL 16 healthy; fresh database migrated V1–V16; `/api/health` reported API/database UP | Production backup schedule/PITR and current-cycle restore test not performed |
| Docker/deployment | Restricted hosted demo live; not production | Render frontend/API and Neon PostgreSQL 16 live; public HTTPS and database health verified; local Docker stack healthy | Free-tier sleep/quotas, no central monitoring or hosted backup drill; no production operations review |
| Frontend and browser tests | Local and deployed browser flows passed | Vitest **7/7**; Vite build passed; local Playwright **4/4**; public Playwright **2/2** against deployed HTTPS service | No broad accessibility/device/browser matrix; limited public flow only |
| Dependency/container security | Mixed; not cleared | NPM audit **0** vulnerabilities for full and production dependencies. Trivy reported **0 HIGH/CRITICAL Ubuntu OS package findings** on backend image | OWASP Dependency-Check Java/CPE findings are untriaged; Trivy Java dependency database was excluded; no penetration test or independent review |

## Verification record

- Backend: `mvn test` — **42 passed, 0 failures/errors/skips**. The clean H2 integration context applied Flyway V1–V16.
- Frontend: `npm test -- --run` — **7 passed in 4 files**; `npm run build` — **passed**. Vite emitted nonfatal React Router module directive warnings.
- NPM: `npm audit --audit-level=high` and `npm audit --omit=dev --audit-level=high` — **0 vulnerabilities** after upgrading `react-router-dom` to 7.18.7.
- Browser: `npx playwright test e2e/release-candidate.pw.js` — **3 passed** against the rebuilt Docker application. The first attempt timed out on a subsequent login; a focused retry passed, followed by the full 3-test suite passing. QA accounts and data are synthetic.
- Docker: backend and frontend images rebuilt; isolated PostgreSQL 16/API/frontend containers healthy. Fresh PostgreSQL completed migrations V1–V16; `/api/health` returned `UP` for API and database.
- Backup/restore: custom-format backup restored to a newly created database. Source and restored row counts matched: 9 users, 6 animals, 4 consultations, and 6 assessments; both schema histories have all 16 successful migrations. The restore did not overwrite the source database.
- Production Compose: configuration parsed with placeholder values only; no deployment occurred.
- AI: authenticated Ollama assessment previously returned `AI_PROVIDER_UNAVAILABLE` when model startup exceeded the provider timeout. Do not use the successful adapter tests or demo-mode browser flow as proof of a live provider.
- Dependency scans: Dependency-Check produced unresolved Java/CPE matches (report under ignored `backend/target`); Trivy result is OS package-only. Docker Scout could not scan because its CLI requires Docker account authentication, which was not available. Findings are not cleared as false positives.

## Security and external service status

OpenAI, Maps, TURN/STUN, SMTP, SMS and ClamAV credentials/services were not provided or live-tested. Video calling is disabled by product scope. Local login and ownership/role regression tests are not a penetration test. Clinical review, credential registry checks, privacy/legal assessment and production operational recovery have not been performed.

## Decision

**Not production-ready and not yet core-functionality complete.** This is a locally verified release candidate with working text workflows. Live AI inference and external professional, security and deployment readiness gates remain unresolved. Do not use AI output as a diagnosis/treatment plan or store production clinical records until qualified review and operational controls are completed.
