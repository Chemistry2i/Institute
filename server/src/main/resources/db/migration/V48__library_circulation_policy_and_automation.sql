CREATE TABLE library_policies (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    loan_days INT NOT NULL DEFAULT 14,
    max_renewals INT NOT NULL DEFAULT 1,
    hold_pickup_hours INT NOT NULL DEFAULT 48,
    reservation_expiry_days INT NOT NULL DEFAULT 7,
    due_reminder_days INT NOT NULL DEFAULT 3,
    first_overdue_notice_days INT NOT NULL DEFAULT 1,
    second_overdue_notice_days INT NOT NULL DEFAULT 7,
    final_overdue_notice_days INT NOT NULL DEFAULT 30,
    fine_grace_days INT NOT NULL DEFAULT 0,
    fine_per_day DECIMAL(19,4) NOT NULL DEFAULT 0,
    fine_cap DECIMAL(19,4) NULL,
    fine_currency CHAR(3) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_library_policies PRIMARY KEY (id),
    CONSTRAINT uq_library_policies_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_library_policies_institution UNIQUE (institution_id),
    CONSTRAINT fk_library_policies_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT ck_library_policy_days CHECK (loan_days > 0 AND reservation_expiry_days > 0),
    CONSTRAINT ck_library_policy_fines CHECK (fine_per_day >= 0 AND (fine_cap IS NULL OR fine_cap >= 0))
);

ALTER TABLE library_reservations
    ADD COLUMN ready_notification_sent_at TIMESTAMP NULL,
    ADD COLUMN pickup_reminder_sent_at TIMESTAMP NULL;

CREATE TABLE library_fine_charges (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    loan_id CHAR(36) NOT NULL,
    due_on DATE NOT NULL,
    assessed_on DATE NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    currency CHAR(3) NOT NULL,
    CONSTRAINT pk_library_fine_charges PRIMARY KEY (id),
    CONSTRAINT uq_library_fine_charge_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_library_fine_charge_day UNIQUE (institution_id, loan_id, due_on, assessed_on),
    CONSTRAINT fk_library_fine_charge_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_fine_charge_loan FOREIGN KEY (institution_id, loan_id)
        REFERENCES library_loans (institution_id, id),
    CONSTRAINT ck_library_fine_charge_positive CHECK (amount > 0)
);
CREATE INDEX ix_library_fine_charge_loan ON library_fine_charges (institution_id, loan_id, due_on, assessed_on);

CREATE TABLE library_automation_events (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    loan_id CHAR(36) NOT NULL,
    event_type VARCHAR(30) NOT NULL,
    due_on DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_library_automation_events PRIMARY KEY (id),
    CONSTRAINT uq_library_automation_event_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_library_automation_event_key UNIQUE (institution_id, loan_id, event_type, due_on),
    CONSTRAINT fk_library_automation_event_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_automation_event_loan FOREIGN KEY (institution_id, loan_id)
        REFERENCES library_loans (institution_id, id)
);
CREATE INDEX ix_library_automation_events_loan
    ON library_automation_events (institution_id, loan_id, due_on);
