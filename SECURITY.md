# Security status

Implemented protections:

- Farmer and veterinarian registration, email/password login, BCrypt password hashing, role claims in signed JWT access tokens, and refresh tokens stored server-side as SHA-256 hashes with rotation and revocation.
- Authenticated endpoints by default; farmer-only animal and assessment controllers; owner-scoped repository queries prevent cross-farmer record access.
- Admin bootstrap only from `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables; admin route namespace requires `ROLE_ADMIN`.
- CORS permits only the configured frontend origin and selected methods/headers.
- Production profile requires `JWT_SECRET` and disables the H2 console.
- Veterinarian documents are restricted by role, limited to 8 MB, signature-checked as PDF/JPEG/PNG, and stored in the database; only administrators can retrieve them. Consultation messages are limited to participants.
- Credential uploads can be sent through ClamAV `zINSTREAM`; `FILE_SCAN_REQUIRED=true` rejects uploads unless the configured scanner is reachable and returns clean.
- Prescription creation is scoped to the assigned active verified veterinarian and linked animal in an accepted consultation; PDF downloads are restricted to participants.
- Emergency events, calls, signals, reminders, and notifications are checked against consultation or farmer ownership in service methods.
- Login, registration, and refresh endpoints use a 30 request/minute in-memory per-IP window; ordinary API/profile requests do not consume that budget. Admin veterinarian decisions and account activation/suspension are recorded in an audit log.
- Refresh sessions are selected under a database row lock, checked for expiry/revocation and active account status, revoked before replacement, and associated to their owner by scalar user ID without a second ORM mapping of the same column.

Remaining limitations: browser tokens are held in `sessionStorage`, so an XSS flaw could expose them; a short-lived cross-tab rotation handoff is temporarily available in `localStorage`. Email verification and password recovery now use one-use hashed tokens and an encrypted retrying outbox, but a live SMTP provider has not been exercised. Audit/security event coverage is incomplete and not tamper-evident; no central monitoring or independent penetration review was performed. ClamAV integration is available, but no live daemon was configured or tested; use `FILE_SCAN_REQUIRED=true` before accepting public uploads. Rate limiting is process-local and resets on restart. Credential verification is manual and is not checked against an official licensing register. Farmer, veterinarian, and admin hard reloads, access-token expiry refresh, and two-tab refresh were verified against rebuilt Docker images; browser restart persistence is not promised by the `sessionStorage` policy. Dependency-check reported CVE matches that require triage; see `docs/PRODUCTION_READINESS_REPORT.md`. HTTPS, secrets management, backups, retention policies, and real-service configuration are deployment responsibilities. Do not expose this project publicly or store sensitive production records.

For local Docker, create `.env` from `.env.example` and set strong database and JWT secrets. The checked-in JWT fallback is for the local default profile only; production profile requires the environment secret. Do not commit `.env` files.

## Production completion branch notes

The frontend nginx response now applies a Content-Security-Policy and limits camera, microphone and geolocation permissions to the same origin; production Caddy already adds HSTS and standard headers. The Spring Boot container uses UID 10001. Image forwarding is opt-in (`AI_VISION_ENABLED=false` by default). These controls passed local config/container checks; they do not replace penetration testing, independent security review, secret management or provider/data privacy review.
# New account action and event controls

Password reset and email verification use random, expiring single-use tokens stored as SHA-256 hashes; rows are locked while consuming tokens. Password reset revokes every refresh session for that account. Generic reset responses reduce account enumeration. Email outbox bodies are AES-GCM encrypted using a key derived from `JWT_SECRET`, erased after SMTP accepts a send, and retried with bounded backoff. Failed login, rejected refresh, and rejected verification/reset events store a one-way hash of the submitted email (where provided) and the remote IP observed by the app. The latest 100 events are admin-only. This is application-level event logging, not a tamper-evident audit store, and forwarded client IP headers are not trusted.

Production SMTP has not been exercised. Rotating the JWT secret without draining or migrating encrypted queued mail makes those queued payloads undecryptable. Configure secure secret rotation before operation.

## 2026-11-06 release scan note

NPM audit reported zero known vulnerabilities. OWASP Dependency-Check completed local analysis and reported CVE matches for several managed dependencies (including Spring Boot/Framework/Security, Tomcat, PostgreSQL JDBC, PDFBox, Jackson, and Log4j). Some CPE matches may be false positives; validate each against vendor advisories and upgrade/fix before production. The generated report is `backend/target/dependency-check-report.html` (ignored build output). OSS Index was unavailable without credentials; Docker Scout was unavailable without Docker login. No credentials were supplied for those services, and no penetration test was performed.
