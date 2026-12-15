-- V131: invigilation claims (payment claims arising from invigilation assignments)

CREATE TABLE IF NOT EXISTS invigilation_claims (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    claim_reference VARCHAR(60) NOT NULL,
    invigilation_assignment_id CHAR(36) NOT NULL,
    staff_account_id CHAR(36) NOT NULL,
    sessions_claimed INT NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    notes VARCHAR(1000) NULL,
    submitted_by CHAR(36) NULL,
    submitted_at TIMESTAMP NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    decision_note VARCHAR(1000) NULL,
    payment_reference VARCHAR(100) NULL,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_invigilation_claim_ref (institution_id, claim_reference)
);
