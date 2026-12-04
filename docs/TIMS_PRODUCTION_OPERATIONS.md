# TIMS Production Operations

## Backup and restore

Run `scripts/backup-tims.sh` on the database host or from a controlled operations runner. The script
uses `mysqldump`, creates a timestamped artifact, and writes a SHA-256 checksum. Backups must be
encrypted at rest, copied off-host, retention-controlled, and restored from a separate environment
during a drill.

Every restore drill must record the drill date, operator, source artifact, restore target, elapsed
time, row-count checks, application health, and pass/fail status.

## Audit retention and export

Set `AUDIT_RETENTION_DAYS` for the institution's approved policy. Audit export is available through
`GET /api/v1/audit/export`, restricted to administration management or audit export permission.
Exports are tenant-scoped and capped at 5,000 records per request. Before destruction or shortened
retention, obtain legal and compliance approval and preserve a dated export.

## Monitoring and alerting

- Monitor `/api/v1/actuator/health`, database connectivity, storage readiness, notification queue depth,
  failed deliveries, dead-letter jobs, and scheduled-report failures.
- Alert on application down, database down, storage not ready, sustained queue growth, repeated 401/403
  bursts, signature-validation failures, backup age, certificate expiry, and failed restore drills.
- Emit structured application logs without passwords, tokens, signatures, card data, or secret values.
- Use institution and environment labels; never combine tenant audit data in shared dashboards.

## On-call workflow

1. Verify health and recent deployment.
2. Identify tenant and affected domain.
3. Preserve logs and audit evidence before rollback.
4. Mitigate using feature disablement or rollback.
5. Validate tenant isolation and critical workflows.
6. Record timeline, root cause, corrective action, owner, and follow-up date.
