CREATE TABLE student_invoice_payment_attempts (
    id CHAR(36) NOT NULL PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    invoice_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    payment_reference VARCHAR(60) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    checkout_url VARCHAR(1000) NULL,
    expires_at TIMESTAMP NOT NULL,
    provider_transaction_id VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_student_invoice_payment_attempt_reference UNIQUE (payment_reference),
    CONSTRAINT uq_student_invoice_payment_attempt_transaction UNIQUE (provider_transaction_id),
    CONSTRAINT uq_student_invoice_payment_attempt_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_student_invoice_payment_attempt_tenant
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_invoice_payment_attempt_invoice
        FOREIGN KEY (institution_id, invoice_id) REFERENCES invoices (institution_id, id),
    CONSTRAINT fk_student_invoice_payment_attempt_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    KEY idx_student_invoice_payment_attempt_invoice (institution_id, invoice_id, status)
);
