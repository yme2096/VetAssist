# Privacy and data handling

This document records implementation observations, not jurisdiction-specific legal advice or a completed privacy assessment. Obtain professional legal/privacy review for every jurisdiction and define controller/processor responsibilities before collecting real user or animal records.

## Data currently handled

- Account data: name, email, optional phone, password hash, role, active/verification state, timestamps and hashed refresh-session token identifiers.
- Farm and animal records: farmer-entered address and animal metadata/notes.
- Health records: structured symptoms, free-text descriptions, assessment summaries, emergency state, prescriptions, treatment/reminder metadata and consultation chat.
- Uploads: credential documents are stored as PostgreSQL binary data; assessment JPEG/PNG bytes are persisted with assessment records. API routes restrict access, but storage encryption/key management and lifecycle deletion are not established by application code.
- Operations: administrator actions are recorded in an audit table. Current audit data is not tamper-evident and has limited query history.

## Provider and access boundaries

- Browser access tokens are kept in session storage; refresh rotation/revocation is server-backed. The app is not designed to guarantee login persistence after browser restart.
- AI and maps credentials are server-side configuration. `AI_VISION_ENABLED` defaults false; emergency handling skips provider calls. When enabled, clinical free text and any attached image may leave the host for the selected AI provider; obtain consent and review provider terms/retention before enabling.
- Ollama should remain host/private-network accessible only and must not be publicly exposed.
- Uploaded credentials require ClamAV in fail-closed production configuration. No live scanner deployment was validated.
- Logs and error paths require production redaction checks; do not place clinical text, credentials or tokens in support tickets or logs.

## Required decisions before production

1. Establish lawful basis/consent, data minimization, retention/deletion, export/access and breach-notification processes.
2. Define veterinary record retention and correction policy with licensed professionals.
3. Document AI/geocoding/email/SMS subprocessors, regions, retention, data transfer and opt-out behavior.
4. Establish encryption at rest and in transit, document-key rotation, backups, least privilege, administrator access reviews and audit retention.
5. Complete accessibility, privacy impact and jurisdictional legal review; publish a user-facing privacy notice before real data collection.

No independent privacy/legal review has been performed.
