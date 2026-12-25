# Admission System — Implementation Plan

## 1. Student Directory Action Buttons (LiveStudentDirectory.tsx)

Present: View profile, Edit profile, Link/Unlink account.

Missing to add (TableRowActions):
- Change status (with reason dialog)
- Delete student (soft delete + audit)
- Financial clearance / permits shortcut
- View results / registrations / documents
- View sponsors
- Reset password / send credentials

## 2. Applicant Portal Missing Features

- Cancel/withdraw application (before offer)
- PRN generation + payment (Flutterwave, pending merchant account)
- Save/resume draft
- Accept/decline offer
- Download offer letter
- Upload additional docs after submission
- View screening status per choice
- Appeal/deferment request
- Notifications (email + in-app): submitted, payment receipt, screening, offer, rejection, doc/fee reminders, registration deadline

## 3. Multi-Programme Application Flow

- One application, multiple programme choices ranked by preference.
- Single application fee (PRN covers one fee).
- Screening: each choice evaluated against its own cut-offs.
- Cascade: if 1st choice fails → 2nd → 3rd...
- Offer issued for highest-ranked qualifying programme only.
- Applicant accepts one → others auto-declined.
- Cancel application available in portal before offer.

## 4. PRN Payment Flow

1. Applicant fills draft (not submitted).
2. System generates PRN for application fee (linked to draft + account).
3. Applicant pays via Flutterwave/bank using PRN.
4. Payment webhook confirms → auto-submit + fee verified.
5. If amount = 0 → skip PRN, auto-submit immediately.
6. Unpaid drafts remain editable; PRN regenerates on retry.

Decisions needed: fee source (per-programme vs global), PRN expiry, webhook idempotency, draft expiry, partial/overpayment, receipts, refunds, offline reconciliation.

## 5. Notifications & Emails

Backend has BrandedEmailTemplateRenderer + notification infra. Wire to: application submitted, payment receipt, screening status, offer letter, rejection, doc/fee reminders, registration deadline.

## 6. Weight Calculation (use existing system, not CUT-OFFS.txt)

Verify `evaluateEligibility` matches implemented rules: UCE/UACE grade points, subject category weights (essential ×3, relevant ×2, desirable ×1), max 3 weighted subjects, max 2 essential, third-best essential ×2, subsidiary pass = 1 point, O-Level contribution, combined weight, merit selection with capacity/scheme/affirmative action. Needs test cases.

## 7. Known Loopholes to Address

**Application integrity:** identity dedup, document authenticity, payment gate before submission, lock after submit, audit trail on applicant actions, rate limiting, file upload validation (size/type/virus), PII encryption, session timeout.

**Selection fairness:** affirmative action config-gated, district quota/sponsorship modeled, deterministic tie-breaking, capacity enforced at offer stage, programme choice cascade, offer expiry.

**Payment/financial:** PRN replay protection, partial/overpayment tracking, refund audit, manual clearance evidence requirement.

**Operational:** bulk status audit, deadline enforcement, waitlist, transfer/deferment workflow, appeal workflow wired to frontend.

## 8. Full Pre-Student Pipeline

Register account → verify contact → apply (draft) → pay fee (PRN) → submit → screen → rank → offer → accept → fee clearance (ENROLMENT policy) → identity verification → matriculation → student record → central registration. Each gate must pass before next; blocking reasons shown to applicant and staff. Audit log at every transition.
