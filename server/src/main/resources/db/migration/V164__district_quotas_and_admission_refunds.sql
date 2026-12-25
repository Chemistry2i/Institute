-- V164: District quotas / sponsorship schemes, admissions-linked fee refunds,
-- and applicant session idle-timeout tracking.

CREATE TABLE IF NOT EXISTS admission_district_quotas (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    intake VARCHAR(120) NOT NULL,
    programme_id UUID NOT NULL,
    district VARCHAR(120) NOT NULL,
    sponsorship_scheme VARCHAR(80) NOT NULL DEFAULT 'DISTRICT_QUOTA',
    seat_quota INTEGER NOT NULL DEFAULT 0,
    score_bonus NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_district_quota_scope UNIQUE (institution_id, intake, programme_id, district, sponsorship_scheme)
);

CREATE INDEX IF NOT EXISTS idx_district_quotas_lookup
    ON admission_district_quotas (institution_id, intake, programme_id, active);

CREATE TABLE IF NOT EXISTS admission_fee_refunds (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    application_id UUID NOT NULL,
    payment_reference VARCHAR(100) NOT NULL,
    amount NUMERIC(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    requested_by UUID,
    reviewed_by UUID,
    decision_note VARCHAR(1000),
    payout_reference VARCHAR(120),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ,
    paid_out_at TIMESTAMPTZ,
    CONSTRAINT chk_admission_refund_amount CHECK (amount > 0),
    CONSTRAINT chk_admission_refund_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'PAID_OUT'))
);

CREATE INDEX IF NOT EXISTS idx_admission_refunds_app
    ON admission_fee_refunds (institution_id, application_id, requested_at DESC);

CREATE INDEX IF NOT EXISTS idx_admission_refunds_status
    ON admission_fee_refunds (institution_id, status, requested_at DESC);

ALTER TABLE applicant_portal_sessions
    ADD COLUMN IF NOT EXISTS last_activity_at TIMESTAMPTZ;

UPDATE applicant_portal_sessions
SET last_activity_at = COALESCE(last_activity_at, issued_at)
WHERE last_activity_at IS NULL;

-- Widen encrypted PII columns so AES-256-GCM ciphertext (with ENCv1: prefix and IV) always fits.
ALTER TABLE admission_applications
    ALTER COLUMN kin_phone TYPE VARCHAR(512),
    ALTER COLUMN kin_email TYPE VARCHAR(512),
    ALTER COLUMN disability_details TYPE TEXT;
