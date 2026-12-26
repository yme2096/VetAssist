# Cold-start operations

The static frontend is the preferred entry point. It checks API readiness on opening, stops checking once ready, and does not send periodic keep-alive traffic. Submitted health messages wait up to five minutes for readiness. A per-submission key protects retries. Pending submissions are kept in the current tab for up to 15 minutes and cleared on success, cancellation or logout. Emergency screening and contact links remain available locally.

## Existing Render services

- Static frontend: https://vetassist-rc-site.onrender.com/ with `VITE_API_URL=https://vetassist-rc-api.onrender.com/api`.
- API: https://vetassist-rc-api.onrender.com/ with `FRONTEND_ALLOWED_ORIGINS` set to the comma-separated exact frontend origins.
- Docker frontend: https://vetassist-rc-web.onrender.com/ remains available.

In the Render Dashboard, set the API's Health Check Path to `/api/health/ready` and the Docker frontend's to `/healthz`. Configure the static site's redirect/rewrite rule with source `/*`, destination `/index.html`, action **Rewrite**. The static build also includes a custom 404 recovery page for hosts that serve it. A rewrite is preferred because it returns HTTP 200 for client-side routes. Do not add a new service or a keep-alive job.

The API reports ready only after Spring Boot accepts traffic and a bounded database check succeeds. Flyway and Hibernate validation remain enabled. Startup logs include the longest buffered Spring startup steps. Slow or failed API requests log an opaque request ID, method, status and duration without request bodies, URLs or credentials. The browser sends an `X-Request-ID` header.

## Verification

After the services have naturally become idle, open the static site and time the initial page, readiness response and assessment completion. Repeat after separate idle periods. A warm request cannot establish cold-start time. Check guest screening, authenticated follow-up, and English and Telugu with synthetic data. Review startup steps in API application logs. Use only approved clinical content; a provider outage must leave local emergency warnings available.
