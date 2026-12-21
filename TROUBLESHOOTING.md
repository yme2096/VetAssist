# Troubleshooting

## Service starting or HTTP 429

Render Free services can sleep. Wait for the startup message to finish or contact a veterinarian immediately for urgent signs. Readiness checks back off and honor Retry-After where provided. A failed write is not automatically replayed. Retry the same unchanged report to reuse its submission key. If 429 persists, wait and inspect Render and application logs. The health endpoint is outside the application's authentication rate limiter, so a 429 there may originate at the hosting edge. The exact source depends on response headers and logs.

## Lost connection

Emergency warnings are generated in the browser. Previously downloaded approved protocol copies are available only on a device that completed an online visit, and only until their six-hour lease expires. Offline withdrawals cannot be checked. If no valid copy exists, contact a veterinarian immediately. Use the opt-in tab draft control to restore unsent observations. Drafts expire after 30 minutes of inactivity and are cleared on sign-out. Photos and consent are never saved in drafts.
An installed browser service worker caches the public application shell only. It does not cache authenticated API responses or animal histories. Browser storage may be cleared by the device.

## AI unavailable

Check the API service environment for AI_ENABLED, AI_PROVIDER, AI_MODEL, AI_BASE_URL and AI_API_KEY. Check Groq quota and provider status without logging the key. Restricted mode and missing reviewed sources can also prevent clinical inference. Emergency screening continues without Groq. Do not disable safety controls to force an answer.

## Database or deployment failure

Inspect the existing service logs and /api/health. Check the database connection and Flyway version. Do not reset or edit applied migrations. If a release fails, inspect compatibility with the current schema before choosing a prior deploy. Restore a verified backup into an isolated database first. Follow MAINTENANCE.md for backups and DEPLOYMENT.md for deployment checks.

## Photos and voice

Photos remain unavailable when the configured scanner is missing. Do not bypass scanning. Voice support depends on browser and language support; type observations if unavailable. Browser speech services may process audio or text externally.
