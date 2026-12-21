# VetAssist final technical report

## Scope

This release preserves the existing application, restricted demonstration mode and database records. It adds public approved-protocol snapshots with a six-hour offline lease, opt-in tab-scoped drafts, idempotent assessment and follow-up submissions, browser speech controls, and separate language review records. Migrations V22–V24 are additive.

## Verification

- Backend regression suite passed with 80 tests. See TESTING.md for repeat commands.
- Frontend regression suite passed with 29 tests and the production build succeeded. A local Playwright offline-shell check passed in English and Telugu at 360px.
- An isolated PostgreSQL 16 container applied migrations through V24. A custom-format dump restored into a separate database with matching Flyway version and a synthetic marker. No production database was restored or modified in this exercise.
- Check the final delivery message and Render dashboard for deployment and live browser results.

## Limits

No qualified clinical approval or Telugu clinical validation was performed. Offline copies can miss withdrawals until their six-hour lease ends. A device must first download approved protocols online. No approved content is manufactured to fill the cache.
Photos require a working malware scanner. Speech support depends on the browser and may use external processing. Free hosting can sleep, throttle or change its limits. Groq quota and reviewed-source availability limit AI assistance.
The isolated restore does not verify a current production backup or scheduled recovery. See MAINTENANCE.md for a secure backup procedure.

## Operations

See MAINTENANCE.md, DEPLOYMENT.md, CLINICAL_REVIEW_GUIDE.md and TROUBLESHOOTING.md. Keep restricted-demo safeguards enabled until qualified review and operational contact verification are complete.
