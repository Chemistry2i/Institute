# TIMS Finance Payment-Provider Threat Model

## Scope

This system intentionally excludes card PAN, CVV, bank-account details, and raw payment-provider payloads.
Payment information must be handled by the external provider or hosted checkout. TIMS stores only
the institution-scoped provider event ID, a SHA-256 payload hash, payment reference, student ID,
currency, amount, payment method label, processing status, timestamps, and error summary.

## Trust boundary

The payment-provider webhook endpoint is public so providers can call it, but it accepts events only
when `X-Payment-Signature` contains a valid HMAC-SHA-256 signature using the configured provider secret.
Callbacks also require the `X-Institution-Code` header so records remain tenant-scoped.
The application does not log or persist the callback body or signature.

## Idempotency

The `(institution_id, provider, provider_event_id)` key prevents duplicate provider events. Reprocessing
the same event is reported as duplicate. Reuse of an event ID with a different payload hash is rejected.
The finance payment key and provider-event key independently protect against duplicate ledger entries.

## Secret configuration

Set `PAYMENT_PROVIDER_WEBHOOK_SECRET` for the default provider. Provider-specific secrets may be supplied
through `app.finance.payment-providers.secrets.<provider>` configuration. Secrets must be stored outside
source control, rotated by redeployment, and never exposed by the administration or integration API.
Signed callbacks for application fees must include `applicationId` instead of `studentId`; TIMS verifies
the configured intake fee and records the payment against that application. Student invoice callbacks
continue to use `studentId`.

## PCI considerations

- No card entry fields or card storage are present in TIMS.
- Provider callbacks must not include card data.
- Callback payload validation permits only identifiers, status, amount, currency, student or application ID,
  payment method, and payment reference.
- TLS and provider signature verification are required in production.
- Operational access to finance records remains tenant-scoped and permission-gated.
