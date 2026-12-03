# Disaster recovery

This runbook is a template. The local RC exercise demonstrated a PostgreSQL custom-format dump restored into a separate database, but no scheduled or off-host backup service is configured.

## Before relying on production data

- Configure scheduled PostgreSQL backups to encrypted, access-controlled storage outside the application host/account.
- Define RPO/RTO with service owners and retain daily/weekly/monthly backups according to approved retention and privacy policy.
- Back up credential/document storage as well as PostgreSQL if storage moves outside the database.
- Alert on backup failure, age, size anomalies and storage capacity. Keep restore credentials separate from app credentials.
- Run recurring restore drills into a network-isolated database. Validate schema version, row counts, critical relationships, application reads and file/document integrity.
- Preserve existing Docker named volumes. Never use `docker compose down -v` as a backup or recovery step.

## Current manual local procedure

From the repository root, with Docker Desktop running:

```powershell
.\backup-vetassist.ps1
.\restore-vetassist.ps1 -BackupFile .\backups\<timestamped-file>.dump
```

The restore helper creates a separate `vetassist_restore_...` database; it does not replace the live database. Protect and remove test restores according to the data retention policy. These helpers are not a scheduler, encryption system, PITR solution, or production DR plan.

## Recovery plan to complete

1. Isolate application writers and identify the newest verified backup.
2. Provision a clean PostgreSQL instance with least-privilege credentials and network restrictions.
3. Restore the backup to a new database and verify migrations/data before changing connection routing.
4. Restore file/object storage and match documents by checksum where used.
5. Update secret-managed connection values, deploy the tested application image and validate health/critical workflows.
6. Retain the failed environment for investigation; do not delete original volumes until recovery is accepted and retention rules allow it.
7. Record actual data-loss window, recovery duration, operator and validation evidence.
