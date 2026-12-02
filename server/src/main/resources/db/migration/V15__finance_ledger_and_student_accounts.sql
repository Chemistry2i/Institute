CREATE TABLE fee_schedules (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(150) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36),
    currency CHAR(3) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_fee_schedules PRIMARY KEY (id),
    CONSTRAINT uq_fee_schedules_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_fee_schedules_code UNIQUE (institution_id, code),
    CONSTRAINT fk_fee_schedules_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_fee_schedules_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_fee_schedules_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id)
);

CREATE TABLE fee_schedule_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    fee_schedule_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    description VARCHAR(180) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    CONSTRAINT pk_fee_schedule_items PRIMARY KEY (id),
    CONSTRAINT fk_fee_schedule_items_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_fee_schedule_items_schedule FOREIGN KEY (institution_id, fee_schedule_id)
        REFERENCES fee_schedules (institution_id, id)
);

CREATE TABLE invoices (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    invoice_number VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    currency CHAR(3) NOT NULL,
    total_amount DECIMAL(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    due_on DATE NOT NULL,
    posted_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_invoices PRIMARY KEY (id),
    CONSTRAINT uq_invoices_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_invoices_number UNIQUE (institution_id, invoice_number),
    CONSTRAINT fk_invoices_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_invoices_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_invoices_period FOREIGN KEY (institution_id, academic_period_id) REFERENCES academic_periods (institution_id, id)
);

CREATE TABLE invoice_lines (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    invoice_id CHAR(36) NOT NULL,
    description VARCHAR(180) NOT NULL,
    quantity DECIMAL(10,3) NOT NULL,
    unit_amount DECIMAL(19,4) NOT NULL,
    line_amount DECIMAL(19,4) NOT NULL,
    CONSTRAINT pk_invoice_lines PRIMARY KEY (id),
    CONSTRAINT fk_invoice_lines_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_invoice_lines_invoice FOREIGN KEY (institution_id, invoice_id) REFERENCES invoices (institution_id, id)
);

CREATE TABLE payment_receipts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payment_reference VARCHAR(60) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    student_id CHAR(36) NOT NULL,
    currency CHAR(3) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_payment_receipts PRIMARY KEY (id),
    CONSTRAINT uq_payment_receipts_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_payment_receipts_reference UNIQUE (institution_id, payment_reference),
    CONSTRAINT uq_payment_receipts_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_payment_receipts_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_payment_receipts_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id)
);

CREATE TABLE payment_allocations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payment_id CHAR(36) NOT NULL,
    invoice_id CHAR(36) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    allocated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_payment_allocations PRIMARY KEY (id),
    CONSTRAINT fk_payment_allocations_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_payment_allocations_payment FOREIGN KEY (institution_id, payment_id) REFERENCES payment_receipts (institution_id, id),
    CONSTRAINT fk_payment_allocations_invoice FOREIGN KEY (institution_id, invoice_id) REFERENCES invoices (institution_id, id)
);

CREATE TABLE payment_reversals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payment_id CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_payment_reversals PRIMARY KEY (id),
    CONSTRAINT uq_payment_reversals_payment UNIQUE (institution_id, payment_id),
    CONSTRAINT uq_payment_reversals_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_payment_reversals_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_payment_reversals_payment FOREIGN KEY (institution_id, payment_id) REFERENCES payment_receipts (institution_id, id)
);

CREATE TABLE ledger_entries (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    currency CHAR(3) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    entry_type VARCHAR(30) NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    source_id CHAR(36) NOT NULL,
    description VARCHAR(240) NOT NULL,
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_ledger_entries PRIMARY KEY (id),
    CONSTRAINT uq_ledger_source UNIQUE (institution_id, source_type, source_id, entry_type),
    CONSTRAINT fk_ledger_entries_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_ledger_entries_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id)
);
CREATE INDEX ix_ledger_student_posted ON ledger_entries (institution_id, student_id, posted_at);

CREATE TABLE finance_adjustments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    currency CHAR(3) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    adjustment_type VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_finance_adjustments PRIMARY KEY (id),
    CONSTRAINT uq_finance_adjustments_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_finance_adjustments_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_finance_adjustments_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id)
);

CREATE TABLE refund_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    currency CHAR(3) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(100) NOT NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_refund_requests PRIMARY KEY (id),
    CONSTRAINT uq_refund_requests_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_refund_requests_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_refund_requests_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id)
);

CREATE TABLE reconciliation_batches (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reconciliation_batches PRIMARY KEY (id),
    CONSTRAINT uq_reconciliation_batches_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT uq_reconciliation_batches_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_reconciliation_batches_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE reconciliation_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    external_reference VARCHAR(100) NOT NULL,
    student_id CHAR(36),
    invoice_number VARCHAR(40),
    amount DECIMAL(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL,
    payment_id CHAR(36),
    message VARCHAR(240),
    CONSTRAINT pk_reconciliation_items PRIMARY KEY (id),
    CONSTRAINT uq_reconciliation_external_reference UNIQUE (institution_id, external_reference),
    CONSTRAINT fk_reconciliation_items_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_reconciliation_items_batch FOREIGN KEY (institution_id, batch_id) REFERENCES reconciliation_batches (institution_id, id),
    CONSTRAINT fk_reconciliation_items_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_reconciliation_items_payment FOREIGN KEY (institution_id, payment_id) REFERENCES payment_receipts (institution_id, id)
);
