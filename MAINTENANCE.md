# VetAssist maintenance

## Routine checks

Open https://vetassist-rc-web.onrender.com/ and check /api/health on the same host.
Inspect the existing vetassist-rc-api and vetassist-rc-web service logs in Render.
A healthy endpoint checks the database; it does not validate Groq or clinical guidance.

From the repository in PowerShell

```powershell
git switch feature/production-completion
git pull --ff-only
Set-Location backend
mvn test
Set-Location ../frontend
npm ci
npm test -- --run
npm run build
Set-Location ..
git status --short --branch
```

Keep .env and database backups outside Git. Never paste keys into tickets, logs or chat.
Use synthetic accounts for testing. Render deploys the existing branch after a push when automatic deployment is enabled. Confirm the deployed commit and health in both services.

## Secrets and rotation

In Render Environment, update AI_API_KEY for the API with a replacement Groq key. Keep AI_PROVIDER=groq, AI_MODEL=openai/gpt-oss-120b and the existing Groq base URL. Revoke the old key after confirming the replacement works. Keep the one-time AI probe disabled outside a controlled verification.
DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD and JWT_SECRET belong in server secrets. Rotate JWT_SECRET in a coordinated maintenance window because existing sessions will become invalid. Rotate database credentials with the database service and API together. Never change a live database password without coordinating connections.
Check configuration names in backend/src/main/resources/application.properties and application-prod.properties. Keep DEMO_MODE enabled and do not publish unreviewed clinical content.

## Backup and recovery

For local Docker Compose, configure .env and start the existing local stack. The backup script writes a PostgreSQL custom-format dump. The restore script creates a separate database and prompts before proceeding.

```powershell
.\backup-vetassist.ps1 -OutputDirectory "$env:USERPROFILE\VetAssist-private-backups"
.\restore-vetassist.ps1 -BackupFile "$env:USERPROFILE\VetAssist-private-backups\YOUR_BACKUP.dump"
```

Inspect the restored database and Flyway history before using it. Encrypt backups, restrict access, retain an off-host copy and test restoration regularly. The scripts target local Compose and do not back up Render automatically.
For Render, use a secure machine with PostgreSQL client tools and the external database connection details. Set PGHOST, PGPORT, PGDATABASE, PGUSER and PGSSLMODE=require in a private shell. Supply PGPASSWORD through your secret manager or a secure prompt. Run pg_dump --format=custom --file=vetassist-private.dump. Never commit or upload the dump to public storage. Restore into an isolated database with pg_restore --no-owner --no-privileges --exit-on-error --dbname=ISOLATED_DATABASE vetassist-private.dump after setting the isolated connection details. Do not point restore at production. Clear secret environment variables when finished.
See DEPLOYMENT.md and TROUBLESHOOTING.md for recovery steps.
