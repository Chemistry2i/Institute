-- V132: sponsorship disbursement tracking columns on sponsorship_allocations.
-- paidAmount/status already exist; these record the disbursement audit trail.

ALTER TABLE sponsorship_allocations
    ADD COLUMN last_disbursement_reference VARCHAR(100) NULL,
    ADD COLUMN last_disbursed_at TIMESTAMP NULL,
    ADD COLUMN disbursement_count INT NOT NULL DEFAULT 0;
