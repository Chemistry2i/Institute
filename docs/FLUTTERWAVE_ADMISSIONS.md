# Flutterwave Admissions Payments

This guide covers setup and operations for the admissions application-fee checkout. Applicants pay through Flutterwave's hosted checkout; the Institute application never collects or stores mobile-money PINs or card details.

## How the workflow works

1. Configure an application fee on an open admissions intake. Fees are charged in UGX.
2. An applicant submits the application. A positive-fee application is saved as `PENDING_PAYMENT`; a zero-fee application is immediately marked `SUBMITTED`.
3. The applicant can start checkout from the secure tracking page. The backend creates and persists a unique payment reference and asks Flutterwave for a hosted checkout URL using the Uganda Mobile Money payment option.
4. The applicant selects an available network (MTN or Airtel) and authorizes payment on Flutterwave. Network availability depends on the merchant account's enabled payment methods.
5. On return, the browser sends the transaction ID and payment reference to the backend. The backend independently verifies the transaction with Flutterwave. The redirect's `status` value is not proof of payment.
6. Flutterwave's webhook provides an additional asynchronous confirmation path. The backend authenticates the webhook and independently verifies the transaction before processing it.
7. Only a verified successful payment with the expected payment reference, amount, and currency is recorded. The application moves to `SUBMITTED`, its history and audit trail are updated, and a confirmation email is queued.

Payment attempts are idempotent. An unexpired pending attempt reuses its checkout link; failed or expired attempts can be retried. A later successful payment is accepted even if the attempt previously appeared failed or expired. Additional successful payments are flagged for finance reconciliation; this integration does not automatically refund duplicate charges.

## Prerequisites

- A Flutterwave merchant account approved to collect Uganda Mobile Money payments.
- MTN and Airtel Uganda Mobile Money enabled for the merchant account. Check the merchant dashboard and a test checkout to confirm which methods are actually available.
- A public HTTPS frontend URL and a public HTTPS API URL reachable by Flutterwave.
- A working admissions database and the V111 migration applied through the deployment's normal Flyway process.
- An email provider configured if applicants should receive the payment confirmation email.

The current integration uses one deployment-level Flutterwave merchant account for all institutions served by this installation. Confirm that this settlement arrangement is appropriate before enabling payments for multiple institutions. Separate merchant accounts per institution are not configured by this implementation.

## Configure server credentials

Set these variables in the backend's ignored local `server/.env` file, the deployment environment, or a secret manager. The `.env.example` contains blank placeholders only.

| Variable | Purpose |
| --- | --- |
| `FLUTTERWAVE_SECRET_KEY` | Server-side Flutterwave API key. Use a test key in test environments and a live key only in production. Never put this value in frontend configuration. |
| `FLUTTERWAVE_WEBHOOK_SECRET_HASH` | The webhook secret hash configured in the Flutterwave dashboard. This is distinct from the API secret key. |
| `FLUTTERWAVE_BASE_URL` | Optional API base URL; defaults to `https://api.flutterwave.com`. Only change it if Flutterwave's current account documentation requires it. |
| `FRONTEND_BASE_URL` | Public frontend origin, for example `https://apply.example.org`. The application appends `/admissions/online-application` for the checkout return URL. |

Example variable names only (do not copy credentials into this file):

```dotenv
FLUTTERWAVE_BASE_URL=https://api.flutterwave.com
FLUTTERWAVE_SECRET_KEY=
FLUTTERWAVE_WEBHOOK_SECRET_HASH=
FRONTEND_BASE_URL=https://apply.example.org
```

Keep all Flutterwave secrets server-side. Do not commit populated `.env` files, put secrets in `VITE_*` variables, or send credentials to applicants. If a key has been exposed, revoke it in Flutterwave and replace it in every environment where it was used.

The application requests `mobilemoneyuganda` and accepts UGX fees. Configure intake fees in UGX; changing an intake fee later does not change the fee snapshot on applications already created.

## Configure the Flutterwave webhook

In the Flutterwave merchant dashboard:

1. Set the webhook URL to `https://<public-api-host>/api/v1/admissions/payment-webhooks/flutterwave` (adjust the API prefix if the deployment uses a different one).
2. Configure the dashboard webhook secret hash and set the exact same value as `FLUTTERWAVE_WEBHOOK_SECRET_HASH` on the backend.
3. Enable the completed-charge notification event supported by the account, normally `charge.completed`.
4. Save the settings and use the dashboard's test delivery feature, if available, after the API is publicly reachable.

The webhook endpoint is public by design, but it does not trust the payload as payment proof. It checks Flutterwave's `verif-hash` header and retrieves the transaction from Flutterwave's API before applying payment. The API must be reachable over HTTPS from Flutterwave. Successful webhook responses use HTTP 200.

## Applicant and staff operations

### Applicant steps

Before opening registration publicly, configure reliable transactional email and SMS delivery and allow the public portal origin in the backend CORS configuration. Both channels are required for new account verification.

1. Register for an applicant portal account with an email address, an E.164 phone number, and a password of at least 12 characters.
2. Verify the email and phone using the separate codes sent to each contact channel, then sign in.
3. Start an application, select an open intake, and review the fee shown before submitting.
4. Choose **Pay application fee** to open Flutterwave checkout, then choose an available Uganda Mobile Money network.
5. After returning to the applicant portal, wait for backend verification. If Mobile Money is still processing, use **Refresh status** after a short wait.
6. If the payment failed or expired, use **Pay application fee** again from the account dashboard. The applicant session is private; never share credentials or session data with support staff.

Older applications created before account registration remain accessible with their existing reference and applicant access token. Applicants can link an older application from the dashboard after verifying account contacts that match the application. Linking does not invalidate the original token.
Applicant account sessions expire after 12 hours; password recovery revokes active sessions.

### Admissions and finance staff

- Review applications only after their stage becomes `SUBMITTED`; applications awaiting payment stay `PENDING_PAYMENT`.
- Check the application history and audit trail when investigating a reported payment.
- If an additional successful charge is flagged, reconcile it with the Flutterwave transaction record and follow the institution's refund policy. Do not mark an unverified payment as successful based only on a screenshot or applicant-provided transaction ID.
- Manual fee verification remains available to authorized staff and must use the recorded application fee amount and currency.

## Rollout checklist

Use the following checklist in a non-production environment before enabling live payments:

- [ ] Confirm the merchant account has Uganda Mobile Money enabled and test availability of both MTN and Airtel options.
- [ ] Configure test API credentials, webhook secret hash, HTTPS frontend return URL, and webhook URL.
- [ ] Apply Flyway migration V111 using the deployment's approved migration and backup process.
- [ ] Configure a positive UGX fee on an open intake and submit a test application.
- [ ] Confirm the application starts as `PENDING_PAYMENT`, remains there while checkout is incomplete, and changes to `SUBMITTED` only after a successful server-side verification.
- [ ] Confirm a zero-fee intake submits immediately without opening checkout.
- [ ] Exercise failed, cancelled, delayed, retried, duplicate-webhook, and duplicate-payment scenarios. Confirm that pending Mobile Money is not falsely marked paid.
- [ ] Confirm the payment confirmation email is queued and the payment reference is visible in the application history/audit records.
- [ ] Replace test keys with production keys only after approval; use the live webhook URL and verify it once more after deployment.

Builds, application starts, database migrations, and automated tests should be run by the release operator in the appropriate environment; this guide does not execute them.

## Troubleshooting

| Symptom | Checks |
| --- | --- |
| Checkout reports that payments are not configured | Set `FLUTTERWAVE_SECRET_KEY` in the backend environment and restart/redeploy the backend. |
| Webhook reports that verification is not configured or rejects the request | Check the dashboard secret hash against `FLUTTERWAVE_WEBHOOK_SECRET_HASH`, including accidental whitespace; confirm Flutterwave sends `verif-hash`. |
| MTN or Airtel is missing at checkout | Confirm Uganda Mobile Money is approved and enabled for the merchant account and available in the selected environment. Availability is controlled by Flutterwave and the account configuration. |
| Applicant returns but still sees pending payment | Mobile Money may complete asynchronously. Refresh the applicant status, check webhook delivery and API reachability, and inspect backend responses without logging credentials. |
| Verification rejects the amount or currency | The application uses the fee snapshot taken at submission. Check the recorded UGX amount and the verified Flutterwave transaction; do not adjust the application based only on a redirect query. |
| Applicant cannot resume tracking | The applicant needs the original application reference and private access token. Do not ask them to send the token through email or chat. |

## Implementation references

- Backend payment configuration: [`application.properties`](../server/src/main/resources/application.properties)
- Flutterwave API client and transaction verification: [`FlutterwaveClient.java`](../server/src/main/java/com/server/TIMS/admissions/application/FlutterwaveClient.java)
- Applicant checkout, callback, and webhook orchestration: [`AdmissionPaymentService.java`](../server/src/main/java/com/server/TIMS/admissions/application/AdmissionPaymentService.java)
- Idempotent payment completion: [`AdmissionPaymentCompletionService.java`](../server/src/main/java/com/server/TIMS/admissions/application/AdmissionPaymentCompletionService.java)
- Payment-attempt and fee-snapshot schema: [`V111 migration`](../server/src/main/resources/db/migration/V111__flutterwave_admission_payment_checkout.sql)
