ALTER TABLE payment_plan_instalments
    ADD COLUMN payment_receipt_id CHAR(36) NULL;

CREATE UNIQUE INDEX uq_payment_plan_instalment_receipt
    ON payment_plan_instalments (institution_id, payment_receipt_id);

ALTER TABLE procurement_supplier_invoices
    ADD COLUMN payment_reference VARCHAR(100) NULL,
    ADD COLUMN payment_method VARCHAR(30) NULL,
    ADD COLUMN settlement_note VARCHAR(500) NULL,
    ADD COLUMN paid_at TIMESTAMP NULL,
    ADD COLUMN paid_by CHAR(36) NULL;

CREATE UNIQUE INDEX uq_supplier_invoice_payment_reference
    ON procurement_supplier_invoices (institution_id, payment_reference);

ALTER TABLE payroll_runs
    ADD COLUMN payment_reference VARCHAR(100) NULL,
    ADD COLUMN settlement_idempotency_key VARCHAR(100) NULL,
    ADD COLUMN settlement_note VARCHAR(500) NULL,
    ADD COLUMN paid_at TIMESTAMP NULL,
    ADD COLUMN paid_by CHAR(36) NULL;

CREATE UNIQUE INDEX uq_payroll_settlement_idempotency
    ON payroll_runs (institution_id, settlement_idempotency_key);
