# TIMS Migration and Recovery Runbook

## Migration rehearsal

1. Create a database snapshot of the latest production-equivalent environment.
2. Restore it into an isolated staging database.
3. Run `./mvnw flyway:info` and `./mvnw flyway:migrate`.
4. Run the focused repository and application test suites.
5. Exercise login, finance, admissions, imports, reports, and audit export.
6. Record row counts and smoke-test results before approving deployment.

## Rollback

Flyway migrations must use forward-compatible schema changes. If an application rollback is required:

1. Stop deployment traffic and preserve the migration log.
2. Restore the application image to the previously approved version.
3. Restore the database snapshot only if the rollback requires schema restoration.
4. Re-run health checks and key tenant-isolation smoke tests.
5. Publish the incident and recovery timeline.

Never run destructive rollback SQL against an unverified snapshot.
