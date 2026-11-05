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

Remaining limitations: browser tokens are held in `sessionStorage`, so an XSS flaw could expose them; a short-lived cross-tab rotation handoff is temporarily available in `localStorage`. There is no email verification, password reset, per-user session management screen, comprehensive audit coverage, security monitoring, or independent penetration review. ClamAV integration is available, but no live daemon was configured or tested; use `FILE_SCAN_REQUIRED=true` before accepting public uploads. Rate limiting is process-local and resets on restart. Credential verification is manual and is not checked against an official licensing register. Farmer, veterinarian, and admin hard reloads, access-token expiry refresh, and two-tab refresh were verified against rebuilt Docker images; browser restart persistence is not promised by the `sessionStorage` policy. HTTPS, secrets management, backups, retention policies, and real-service configuration are deployment responsibilities. Do not expose this project publicly or store sensitive production records.

For local Docker, create `.env` from `.env.example` and set strong database and JWT secrets. The checked-in JWT fallback is for the local default profile only; production profile requires the environment secret. Do not commit `.env` files.
