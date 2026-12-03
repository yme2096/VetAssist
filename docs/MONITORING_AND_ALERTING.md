# Monitoring and alerting

Monitoring is not provisioned by this repository. `/api/health` reports application/database health for local Compose checks; it is not a full external dependency or clinical-service readiness probe.

## Minimum production signals

- Availability: HTTPS endpoint, frontend route, backend health and database connectivity; alert on sustained failure, restart loops, migration failure and disk exhaustion.
- Runtime: CPU, memory, JVM heap/GC, thread pool, HTTP latency/error rate, PostgreSQL connections/locks/slow queries, volume capacity and backup age.
- Security: login/refresh failures, throttling, repeated authorization denials, admin changes, credential upload scanner failures, and abnormal access patterns.
- Workflow: consultation request/accept delay, emergency queue age, care notification generation lag, provider timeout/error, ClamAV unavailable/rejection, TURN allocation/relay health, outbound delivery state once adapters exist.
- AI governance: provider/model/version, request count/latency/cost and output validation failures with no patient free text, images, tokens, or credentials in logs. Define retention and access control before enabling provider usage records.

## Operational requirements

- Centralize structured logs with access control, retention and secret/PII redaction. Do not log passwords, JWTs, refresh tokens, API keys, raw credential documents or full clinical descriptions.
- Use metrics/traces that avoid farmer identifiers and clinical payloads. Define service ownership and on-call escalation.
- Test alerts with synthetic failures and document response steps. Health checks should not disclose secrets or internal stack traces.
- Add provider-specific readiness probes and an independent synthetic check. Never infer that AI, email, SMS, maps, ClamAV or TURN is healthy from the core API probe.
- Create incident response, key rotation, data breach, backup recovery and clinical safety escalation procedures.

No monitoring service, alert routing, production SLO, or live incident simulation has been configured or verified.
