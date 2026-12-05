# TIMS Production Operations

## Backup and restore

Run `scripts/backup-tims.sh` on the database host or from a controlled operations runner. The script
uses `mysqldump`, creates a timestamped artifact, and writes a SHA-256 checksum. Backups must be
encrypted at rest, copied off-host, retention-controlled, and restored from a separate environment
during a drill.

Every restore drill must record the drill date, operator, source artifact, restore target, elapsed
time, row-count checks, application health, and pass/fail status.

TIMS can poll an operations-owned verification endpoint when `BACKUP_VERIFICATION_URL` is set. The
endpoint must use HTTPS and return JSON with boolean `backupVerified` and `restoreVerified` fields and
a UTC ISO-8601 `verifiedAt` timestamp. The timestamp must be no more than 24 hours old. Set
`BACKUP_VERIFICATION_TOKEN` only when the endpoint requires a bearer token, and provision it through
deployment secrets. A missing URL is reported as `NOT_CONFIGURED`; it does not mean a backup passed.

## Upload scanning

Set `ANTIVIRUS_ENABLED=true` and configure `CLAMAV_HOST`, `CLAMAV_PORT`, and
`ANTIVIRUS_TIMEOUT_MS` to enable ClamAV scanning. Keep the scanner on a private network. Uploads fail
closed when scanning is enabled but unavailable or when the scanner returns an invalid response.
The default is disabled, so production deployments accepting uploads must explicitly enable and
monitor the scanner.

## FX rate feed

An optional scheduled feed can ingest effective-dated rates. Configure `FX_RATE_FEED_URL` with an
HTTPS endpoint and optionally `FX_RATE_FEED_TOKEN` as a bearer token; `FX_RATE_FEED_INTERVAL_MS`
defaults to one day. The endpoint must return a JSON object with a `rates` array. Each row has
`institutionId` (an active TIMS institution UUID), three-letter `baseCurrency` and `quoteCurrency`,
positive numeric `rate` representable as `DECIMAL(14,6)`, and ISO `effectiveDate` no more than 14 days
old and not in the future. Duplicate institution/currency/date keys are rejected. Repeated feeds
update the active exact-date rate; an inactive existing rate remains inactive. With no feed URL,
manual FX-rate entry remains available and no feed requests are made. Select and validate the FX
provider and its data terms institutionally; TIMS does not provide a market-data subscription.

## Retention and export

Set `AUDIT_RETENTION_DAYS` for the institution's approved policy. Audit export is available through
`GET /api/v1/audit/export`, restricted to administration management or audit export permission.
Exports are tenant-scoped and capped at 5,000 records per request. Before destruction or shortened
retention, obtain legal and compliance approval and preserve a dated export. Retention policies are
previewed before requesting approval; execution requires a second, independent administrator's
approval. Supported scopes are `AUDIT_EVENTS`, rejected/withdrawn `JOB_APPLICANT_PII` (anonymized),
terminal `NOTIFICATION_DELIVERIES`, and `INTEGRATION_LOGS`. Do not use the operational-log scopes as
a substitute for approved student-record, finance, or statutory-record retention schedules.

## External integrations

Payment callbacks are received at `POST /api/v1/finance/payment-provider-webhooks/{provider}` and
use `X-Payment-Signature` with an HMAC-SHA256 hex signature over the raw request body. Configure
`PAYMENT_PROVIDER_WEBHOOK_SECRET`, or a provider-specific secret through
`APP_FINANCE_PAYMENT_PROVIDERS_SECRETS_<PROVIDER>`. Learning video attendance callbacks are received
at `POST /api/v1/learning/webhooks/integration-attendance/{institutionId}` and use
`TIMS_LEARNING_INTEGRATION_WEBHOOK_SECRET` (at least 32 characters). Their signature is HMAC-SHA256
hex over the UTF-8 string `institutionId|integrationId|studentId|eventReference|attendedMinutes`,
with UUIDs in lowercase canonical form and an optional `sha256=` prefix. Native Zoom/Teams/BBB API
credentials and vendor-specific adapters are not bundled. Provision all secrets using the deployment
secret manager, never in frontend settings or source control. Keep provider-specific setup and
incident contacts in the institution's operations runbook.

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
