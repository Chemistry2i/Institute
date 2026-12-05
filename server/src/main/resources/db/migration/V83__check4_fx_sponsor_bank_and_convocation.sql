ALTER TABLE invoices
    ADD COLUMN functional_currency CHAR(3) NOT NULL DEFAULT 'UGX',
    ADD COLUMN functional_exchange_rate DECIMAL(20,10) NULL;

UPDATE invoices
SET functional_exchange_rate = 1.0000000000
WHERE currency = 'UGX';

CREATE TABLE fx_settlements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    invoice_id CHAR(36) NOT NULL,
    payment_id CHAR(36) NOT NULL,
    source_currency CHAR(3) NOT NULL,
    source_amount DECIMAL(19,4) NOT NULL,
    target_currency CHAR(3) NOT NULL,
    target_amount DECIMAL(19,4) NOT NULL,
    conversion_rate DECIMAL(20,10) NOT NULL,
    realized_gain_loss_ugx DECIMAL(19,4) NOT NULL DEFAULT 0,
    idempotency_key VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_fx_settlements PRIMARY KEY (id),
    CONSTRAINT uq_fx_settlement_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT uq_fx_settlement_payment UNIQUE (institution_id, payment_id),
    CONSTRAINT fk_fx_settlement_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_fx_settlement_invoice FOREIGN KEY (institution_id, invoice_id)
        REFERENCES invoices (institution_id, id),
    CONSTRAINT fk_fx_settlement_payment FOREIGN KEY (institution_id, payment_id)
        REFERENCES payment_receipts (institution_id, id)
);

CREATE INDEX ix_fx_settlement_invoice ON fx_settlements (institution_id, invoice_id);

ALTER TABLE sponsorships
    ADD CONSTRAINT uq_sponsorship_tenant_id UNIQUE (institution_id, id);

CREATE TABLE sponsor_consolidated_invoices (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    sponsorship_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    invoice_number VARCHAR(40) NOT NULL,
    currency CHAR(3) NOT NULL,
    total_amount DECIMAL(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_sponsor_consolidated_invoices PRIMARY KEY (id),
    CONSTRAINT uq_sponsor_invoice_period UNIQUE (institution_id, sponsorship_id, academic_period_id),
    CONSTRAINT uq_sponsor_invoice_number UNIQUE (institution_id, invoice_number),
    CONSTRAINT uq_sponsor_invoice_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_sponsor_invoice_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_sponsor_invoice_sponsorship FOREIGN KEY (institution_id, sponsorship_id)
        REFERENCES sponsorships (institution_id, id),
    CONSTRAINT fk_sponsor_invoice_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id)
);

CREATE TABLE sponsor_consolidated_invoice_lines (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    consolidated_invoice_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    source_invoice_id CHAR(36) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_sponsor_consolidated_invoice_lines PRIMARY KEY (id),
    CONSTRAINT fk_sponsor_invoice_lines_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_sponsor_invoice_lines_invoice FOREIGN KEY (institution_id, consolidated_invoice_id)
        REFERENCES sponsor_consolidated_invoices (institution_id, id),
    CONSTRAINT fk_sponsor_invoice_lines_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_sponsor_invoice_lines_source FOREIGN KEY (institution_id, source_invoice_id)
        REFERENCES invoices (institution_id, id)
);

CREATE INDEX ix_sponsor_invoice_lines_invoice
    ON sponsor_consolidated_invoice_lines (institution_id, consolidated_invoice_id);

ALTER TABLE convocation_events
    ADD CONSTRAINT uq_convocation_event_tenant_id UNIQUE (institution_id, id);

CREATE TABLE convocation_attendees (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    event_id CHAR(36) NOT NULL,
    candidate_id CHAR(36) NOT NULL,
    guest_tickets INT NOT NULL DEFAULT 0,
    gown_size VARCHAR(12) NULL,
    gown_status VARCHAR(16) NOT NULL DEFAULT 'NOT_REQUESTED',
    seat_number VARCHAR(24) NOT NULL,
    award_classification VARCHAR(80) NOT NULL,
    ticket_code VARCHAR(36) NOT NULL,
    checked_in_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_convocation_attendees PRIMARY KEY (id),
    CONSTRAINT uq_convocation_attendee UNIQUE (institution_id, event_id, candidate_id),
    CONSTRAINT uq_convocation_ticket UNIQUE (institution_id, ticket_code),
    CONSTRAINT uq_convocation_seat UNIQUE (institution_id, event_id, seat_number),
    CONSTRAINT fk_convocation_attendee_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_convocation_attendee_event FOREIGN KEY (institution_id, event_id)
        REFERENCES convocation_events (institution_id, id),
    CONSTRAINT fk_convocation_attendee_candidate FOREIGN KEY (institution_id, candidate_id)
        REFERENCES graduation_candidates (institution_id, id)
);

CREATE INDEX ix_convocation_attendees_classification
    ON convocation_attendees (institution_id, event_id, award_classification, seat_number);
