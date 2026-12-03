# VetAssist production gap analysis

Audit date: 2026-11-06. Scope: inspected the React/Vite pages, Spring controllers/services/repositories/entities, Flyway V1–V12, security configuration, provider adapters, WebRTC signaling/client, reminder scheduler, Compose/Caddy files, and existing unit/integration/browser test definitions. This report describes source behavior and test evidence; it is not a clinical or penetration-test report.

## Feature matrix

| Area | Source-grounded status | Test performed and result | External dependency | Remaining gap / blocker |
|---|---|---|---|---|
| Farmer registration, login, JWT access, refresh rotation, logout | PARTIALLY IMPLEMENTED | Backend integration tests cover one-use verification/reset, password hashing, refresh revocation/rotation/replay/logout/expiry and ownership. | SMTP required for account actions | MFA, device management, distributed rate limits and browser tests of new account screens remain. |
| Farmer profile and farms | PARTIALLY IMPLEMENTED | Existing farmer UI/API integration checks; single-farm GET/PUT is implemented. | None | Only one farm profile is modeled; no paginated farm management or account/privacy controls. |
| Animals and ownership | IMPLEMENTED BUT NOT SUFFICIENTLY TESTED | Backend cross-owner checks and browser creation/history journey passed in the prior rebuilt-stack run. | Persistent PostgreSQL | No animal photo management; requests/lists are not paginated or filterable; deletion is hard delete. Add full edit/delete journey and retention policy review. |
| Animal history, assessments, prescriptions, withdrawal periods | PARTIALLY IMPLEMENTED | Backend integration tests cover prescription permission and stored withdrawal periods; prior browser suite downloaded a prescription PDF. | PDF generation is local | History is assembled from current records; completeness, corrections, and deletion/retention semantics need product/legal review. |
| Vaccination, deworming, follow-up reminders | PARTIALLY IMPLEMENTED | Reminder persistence was exercised in the prior browser run; unique `(user_id, care_record_id)` constraint prevents duplicate notification rows. | Scheduler process | Hourly in-process scheduler is not clustered/leader-elected; no consultation/withdrawal reminders or outbound delivery adapters; retry/delivery status and timezone policy are incomplete. |
| Veterinarian onboarding and credentials | PARTIALLY IMPLEMENTED | File signature/scanner protocol and manual admin approval flows have regression coverage. | ClamAV in fail-closed production configuration | No email verification or authoritative licensing-register integration. Documents are stored as PostgreSQL BYTEA without separately verified encryption-at-rest/key lifecycle. Manual review is not authority verification. |
| Veterinarian availability and consultation workflows | IMPLEMENTED BUT NOT SUFFICIENTLY TESTED | Atomic acceptance integration regression and role/ownership checks pass; prior browser journey accepted a consultation. | None for local app | Lack of paginated queues, rich working hours, and enough race/load testing; suspension should revoke sessions immediately rather than only blocking next JWT filter lookup. |
| Persistent consultation chat | PARTIALLY IMPLEMENTED | Prior browser scenario verified messages persisted through route remount. | PostgreSQL | REST polling, unpaginated history, no delivery/read receipts, no websocket push, retention and high-volume contention not verified. |
| WebRTC audio/video | IMPLEMENTED BUT UNVERIFIED | Backend state/signaling and TURN credential configuration tests pass; no two-device media test has been performed. | HTTPS, browser permissions, STUN/TURN, reachable network | Need two authenticated devices, accept/decline/end, ICE, relay, network switch, reconnect and mobile permission tests. Signaling rows need expiry/cleanup and bounded polling. |
| Nearby veterinarian discovery | PARTIALLY IMPLEMENTED | Geocoding adapter and coordinate/config tests pass. | Google Geocoding key/billing; user location permission | Straight-line distance and directions URL exist; no embedded map, no road distance, live hours or verified external license lookup. Live geocoding was not exercised. |
| Emergency screen and escalation | IMPLEMENTED BUT NOT SUFFICIENTLY TESTED | Rule detector and AssessmentService test verify AI/RAG bypass; prior browser journey saw emergency alert/escalation. | Nearby active/verified doctors improve response but are not required to display precautions | Keyword rules can miss emergencies; cannot guarantee clinical coverage or clinician response. No emergency telephone integration. Image inputs are bypassed in this path and now explicitly labelled. |
| OpenAI/Ollama assessment | PARTIALLY IMPLEMENTED | Mock-provider response validation, timeout/failure fallback, reviewed-source gate and emergency bypass tests pass. | Real provider key or local Ollama model; reviewed veterinary sources | No live inference, health/cost/usage monitoring, bounded retries/circuit breaker, vision-model validation, or independent clinical assessment. AI output is not a diagnosis. Branch adds explicit opt-in image forwarding with tests for refusal when disabled; provider tests remain simulated. |
| Veterinary knowledge management / RAG | PARTIALLY IMPLEMENTED | Source approval and provider tests exercise lexical retrieval contract; no semantic retrieval evaluation. | Veterinarian reviewers and licensed source material | V14 chunks and admin text/PDF/TXT ingestion added; cosine semantic ranking uses OpenAI embeddings when configured. No live provider retrieval test, OCR, version/revocation or retrieval-quality evaluation; missing key falls back to lexical ranking. |
| Admin platform and audit | PARTIALLY IMPLEMENTED | Admin role denial, verification/activation, analytics and audit read paths are covered by integration/browser tests in existing reports. | None | Account lists and audit are unpaginated (audit capped to latest 100); no consultation/emergency operations console, security event monitor, tamper-evident audit chain, access review, or analytics time series. |
| Email/SMS and account recovery | PARTIALLY IMPLEMENTED | V13 one-use token lifecycle, generic reset response, refresh revocation, AES-GCM encrypted outbox, bounded retries and admin status/retry; backend tests pass. | SMTP credentials required | No live SMTP/bounce handling, SMS, key rotation or outbox retention/cleanup. |
| API security and privacy | PARTIALLY IMPLEMENTED | Existing tests cover cross-owner access, roles, refresh replay/expiry, CORS, throttling, and inert browser input. | Distributed rate-limit store and production secrets management | Auth throttling is per-process/IP; no formal penetration test, dependency/SBOM audit, secret manager, broad hostile-file corpus, account MFA, privacy/retention workflows or professional privacy review. Branch adds restrictive frontend CSP/Permissions-Policy; response headers and nginx syntax were verified in a container. Previous backend image/header checks passed; current V13/V14 code needs fresh Docker verification. |
| Database integrity and recovery | IMPLEMENTED BUT NOT SUFFICIENTLY TESTED | PostgreSQL 16 clean install reached V12; isolated custom-format backup/restore count comparison passed in the RC run. | Managed/secured backup storage | No scheduled encrypted off-host backups, PITR, retention automation, tested rollback/forward-repair runbook for production, or production-sized index/load evaluation. Applied migrations are retained; future changes must be additive. |
| Docker/deployment | PARTIALLY IMPLEMENTED | Prior local Compose/Caddy checks; V13–V15 latest source not rebuilt in Docker yet. | DNS, TLS, secrets manager, monitored host, backup target | No production host; no resource limits, central monitoring, rollout/rollback, image scan/signing, external probes; latest image check still pending. |
| Frontend product behavior | PARTIALLY IMPLEMENTED | Vitest and 3 browser scenarios passed in the RC run; desktop/mobile smoke checks were included. | Browser support; external services for full workflows | Large pages are compressed source; missing pagination, full accessibility audit, error boundaries, skeletons, comprehensive Telugu translation, automated screenshots across major pages, and clear account/privacy settings. |
| Quality/security assurance | PARTIALLY IMPLEMENTED | Backend 28 tests, frontend 1 unit test, Vite build, 3 prior Playwright tests; see final branch run below. | Independent testers and CI | No load/stress benchmark, penetration test, SAST/DAST, dependency vulnerability gate, or live two-party/external-provider testing. |

## Immediate engineering work started on `feature/production-completion`

- Refuse to forward uploaded images to a model unless `AI_VISION_ENABLED=true`; default is off because a model identifier does not prove vision capability. Emergency flow remains offline and marks images not analyzed. New backend regression tests cover both cases.
- Add clear UI disclosure when a model is not vision-enabled or emergency rules bypass the image.
- Add frontend CSP and camera/microphone/geolocation Permissions-Policy headers.
- Run the Java backend container as an unprivileged UID.

These changes are not production certification. The latest verification addendum below supersedes earlier pending counts in this report.

## Verification addendum — 2026-11-06

- Added V13 one-use email verification/password recovery tokens, encrypted outbox, delivery retries and admin delivery status/retry. SMTP credentials were unavailable; live mail is unverified.
- Added V14 veterinarian-reviewed knowledge document chunks, bounded PDF/TXT extraction and optional OpenAI embeddings with lexical fallback. Unit/integration coverage passed; no live embedding API request or retrieval-quality evaluation was run.
- Added V15 security event records and admin view. This is not comprehensive security-event coverage or tamper-evident audit logging.
- `mvn test`: 38 passed, 0 failed/errors/skipped. `npm test -- --run`: 4 passed. `npm run build`: passed.
- Current Docker backend/frontend images built. A new isolated PostgreSQL 16 database applied migrations V1–V15 successfully; API/database health was UP. Playwright ran against this Docker app: 3 passed after correcting an ambiguous test locator.
- Custom-format PostgreSQL backup restored into a second PostgreSQL 16 container with matching `animal` counts (6); a backend restart preserved those rows.
- Production Compose configuration parsed with placeholders. Both NPM audits reported 0 vulnerabilities. OWASP Dependency-Check completed after disabling OSS Index (HTTP 401) and reported CVE matches across Spring Boot/Framework/Security, Tomcat, PostgreSQL JDBC, PDFBox, Jackson, Log4j and mail/validation components. CPE matches require advisory/version triage; no dependency updates were applied. Docker Scout was unavailable without Docker login. Trivy status is recorded in `PRODUCTION_READINESS_REPORT.md`.
- A local `qwen2.5:3b` Ollama model produced a structured response through its OpenAI-compatible endpoint using synthetic animal observations. That does not establish VetAssist end-to-end inference or clinical quality.

The matrix above remains a gap analysis: real SMTP, Maps, TURN, ClamAV, two-device calls, production infrastructure, clinical validation and independent penetration testing remain unverified.

## Release blockers before production

1. Decide jurisdictions, privacy/retention terms and clinical governance with qualified professionals.
2. Implement and test email verification, account recovery and appropriate account hardening.
3. Build versioned document ingestion and semantic retrieval with licensed, veterinarian-approved materials and revocation.
4. Exercise configured AI and vision providers on synthetic cases with independent veterinary review; maintain emergency rule validation.
5. Validate ClamAV and secure private document storage/retention.
6. Test WebRTC between two real clients over separate networks, including TURN relay and recovery.
7. Configure actual email/SMS/geocoding/monitoring/backup services and verify delivery/failure behavior.
8. Add pagination, distributed rate limits, audit integrity, operational dashboards, security/dependency testing, and production load/restore exercises.
9. Deploy only to an operator-controlled HTTPS environment with secret management and tested backups.

No remote push or public deployment is part of this branch task.
