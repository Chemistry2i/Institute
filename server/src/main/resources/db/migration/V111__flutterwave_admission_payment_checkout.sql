ALTER TABLE admission_applications
    ADD COLUMN application_fee_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN application_fee_currency CHAR(3) NOT NULL DEFAULT 'UGX';

UPDATE admission_applications app
JOIN admission_intakes intake
  ON intake.institution_id = app.institution_id
 AND LOWER(intake.name) = LOWER(app.intake)
SET app.application_fee_amount = intake.application_fee_amount;

UPDATE admission_applications app
SET app.application_fee_verified = TRUE
WHERE EXISTS (
    SELECT 1
    FROM admission_fee_payments payment
    WHERE payment.institution_id = app.institution_id
      AND payment.application_id = app.id
);

UPDATE admission_applications
SET stage = 'PENDING_PAYMENT'
WHERE stage IN ('SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING')
  AND application_fee_verified = FALSE
  AND application_fee_amount > 0;

CREATE TABLE admission_payment_attempts (
    id CHAR(36) NOT NULL PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    payment_reference VARCHAR(80) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    checkout_url VARCHAR(1000) NULL,
    expires_at TIMESTAMP NOT NULL,
    provider_transaction_id VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_admission_payment_attempt_reference (payment_reference),
    UNIQUE KEY uk_admission_payment_attempt_transaction (provider_transaction_id),
    UNIQUE KEY uk_admission_payment_attempt_tenant_id (institution_id, id),
    KEY idx_admission_payment_attempt_application (institution_id, application_id, status),
    CONSTRAINT fk_admission_payment_attempt_application_tenant
        FOREIGN KEY (institution_id, application_id)
        REFERENCES admission_applications (institution_id, id)
);
