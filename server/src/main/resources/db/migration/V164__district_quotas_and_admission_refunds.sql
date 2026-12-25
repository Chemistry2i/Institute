-- V164: District quotas / sponsorship schemes, admissions-linked fee refunds,
-- and applicant session idle-timeout tracking (MySQL 8.0 compatible).

CREATE TABLE IF NOT EXISTS admission_district_quotas (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    intake VARCHAR(120) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    district VARCHAR(120) NOT NULL,
    sponsorship_scheme VARCHAR(80) NOT NULL DEFAULT 'DISTRICT_QUOTA',
    seat_quota INT NOT NULL DEFAULT 0,
    score_bonus NUMERIC(6,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_district_quota_scope UNIQUE (institution_id, intake, programme_id, district, sponsorship_scheme)
);

SET @add_idx_dq = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'admission_district_quotas'
       AND index_name = 'idx_district_quotas_lookup') = 0,
    'CREATE INDEX idx_district_quotas_lookup ON admission_district_quotas (institution_id, intake, programme_id, active)',
    'SELECT 1'
);
PREPARE stmt_dq FROM @add_idx_dq;
EXECUTE stmt_dq;
DEALLOCATE PREPARE stmt_dq;

CREATE TABLE IF NOT EXISTS admission_fee_refunds (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    payment_reference VARCHAR(100) NOT NULL,
    amount NUMERIC(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    requested_by CHAR(36) NULL,
    reviewed_by CHAR(36) NULL,
    decision_note VARCHAR(1000) NULL,
    payout_reference VARCHAR(120) NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL,
    paid_out_at TIMESTAMP NULL,
    CONSTRAINT chk_admission_refund_amount CHECK (amount > 0),
    CONSTRAINT chk_admission_refund_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'PAID_OUT'))
);

SET @add_idx_ref_app = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'admission_fee_refunds'
       AND index_name = 'idx_admission_refunds_app') = 0,
    'CREATE INDEX idx_admission_refunds_app ON admission_fee_refunds (institution_id, application_id, requested_at DESC)',
    'SELECT 1'
);
PREPARE stmt_ref_app FROM @add_idx_ref_app;
EXECUTE stmt_ref_app;
DEALLOCATE PREPARE stmt_ref_app;

SET @add_idx_ref_status = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'admission_fee_refunds'
       AND index_name = 'idx_admission_refunds_status') = 0,
    'CREATE INDEX idx_admission_refunds_status ON admission_fee_refunds (institution_id, status, requested_at DESC)',
    'SELECT 1'
);
PREPARE stmt_ref_status FROM @add_idx_ref_status;
EXECUTE stmt_ref_status;
DEALLOCATE PREPARE stmt_ref_status;

SET @add_col_last_activity = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE()
       AND table_name = 'applicant_portal_sessions'
       AND column_name = 'last_activity_at') = 0,
    'ALTER TABLE applicant_portal_sessions ADD COLUMN last_activity_at TIMESTAMP NULL',
    'SELECT 1'
);
PREPARE stmt_last_act FROM @add_col_last_activity;
EXECUTE stmt_last_act;
DEALLOCATE PREPARE stmt_last_act;

UPDATE applicant_portal_sessions
SET last_activity_at = COALESCE(last_activity_at, issued_at)
WHERE last_activity_at IS NULL;

-- Widen encrypted PII columns so AES-256-GCM ciphertext (with ENCv1: prefix and IV) always fits.
ALTER TABLE admission_applications
    MODIFY COLUMN kin_phone VARCHAR(512) NOT NULL,
    MODIFY COLUMN kin_email VARCHAR(512) NULL,
    MODIFY COLUMN disability_details TEXT NULL;
