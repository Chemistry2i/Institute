ALTER TABLE staff_profiles
    ADD COLUMN primary_academic_unit_id CHAR(36) NULL,
    ADD CONSTRAINT fk_staff_profiles_primary_unit
        FOREIGN KEY (institution_id, primary_academic_unit_id)
        REFERENCES academic_units (institution_id, id);

CREATE TABLE staff_contracts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    contract_type VARCHAR(30) NOT NULL,
    reference VARCHAR(80) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(1000) NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_contracts PRIMARY KEY (id),
    CONSTRAINT uq_staff_contracts_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_contracts_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_contracts_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_contracts_creator FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_contracts_staff ON staff_contracts (institution_id, account_id, starts_on);

CREATE TABLE staff_qualifications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    credential VARCHAR(150) NOT NULL,
    awarding_body VARCHAR(150) NOT NULL,
    credential_reference VARCHAR(100) NULL,
    awarded_on DATE NULL,
    expires_on DATE NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verification_note VARCHAR(1000) NULL,
    verified_by CHAR(36) NULL,
    verified_at TIMESTAMP NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_qualifications PRIMARY KEY (id),
    CONSTRAINT uq_staff_qualifications_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_qualifications_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_qualifications_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_qualifications_creator FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_qualifications_verifier FOREIGN KEY (institution_id, verified_by) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_qualifications_staff ON staff_qualifications (institution_id, account_id, created_at);

CREATE TABLE staff_leave_balances (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    leave_year INT NOT NULL,
    annual_allowance_days DECIMAL(6,2) NOT NULL,
    carry_over_days DECIMAL(6,2) NOT NULL DEFAULT 0,
    updated_by CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_leave_balances PRIMARY KEY (id),
    CONSTRAINT uq_staff_leave_balances_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_staff_leave_balance UNIQUE (institution_id, account_id, leave_year),
    CONSTRAINT fk_staff_leave_balances_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_leave_balances_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_leave_balances_actor FOREIGN KEY (institution_id, updated_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_staff_leave_allowance_nonnegative CHECK (annual_allowance_days >= 0 AND carry_over_days >= 0)
);

CREATE TABLE staff_leave_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    leave_type VARCHAR(40) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    requested_days DECIMAL(6,2) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decision_note VARCHAR(1000) NULL,
    requested_by CHAR(36) NOT NULL,
    decided_by CHAR(36) NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP NULL,
    CONSTRAINT pk_staff_leave_requests PRIMARY KEY (id),
    CONSTRAINT uq_staff_leave_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_leave_requests_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_leave_requests_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_leave_requests_requester FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_leave_requests_decider FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_staff_leave_dates CHECK (ends_on >= starts_on AND requested_days > 0)
);
CREATE INDEX ix_staff_leave_requests_staff ON staff_leave_requests (institution_id, account_id, requested_at);
CREATE INDEX ix_staff_leave_requests_queue ON staff_leave_requests (institution_id, status, requested_at);

CREATE TABLE staff_workload_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    assignment_title VARCHAR(120) NOT NULL,
    academic_unit_id CHAR(36) NULL,
    course_unit_id CHAR(36) NULL,
    academic_period_id CHAR(36) NULL,
    workload_hours DECIMAL(7,2) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_workload_assignments PRIMARY KEY (id),
    CONSTRAINT uq_staff_workload_assignments_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_workload_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_workload_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_workload_unit FOREIGN KEY (institution_id, academic_unit_id) REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_staff_workload_course FOREIGN KEY (institution_id, course_unit_id) REFERENCES course_units (institution_id, id),
    CONSTRAINT fk_staff_workload_period FOREIGN KEY (institution_id, academic_period_id) REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_staff_workload_assigner FOREIGN KEY (institution_id, assigned_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_staff_workload_target CHECK ((academic_unit_id IS NOT NULL AND course_unit_id IS NULL) OR (academic_unit_id IS NULL AND course_unit_id IS NOT NULL)),
    CONSTRAINT ck_staff_workload_hours CHECK (workload_hours > 0 AND (ends_on IS NULL OR ends_on >= starts_on))
);
CREATE INDEX ix_staff_workload_staff ON staff_workload_assignments (institution_id, account_id, active, starts_on);

CREATE TABLE staff_role_history (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    previous_roles VARCHAR(2000) NOT NULL,
    new_roles VARCHAR(2000) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    actor_user_id CHAR(36) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_role_history PRIMARY KEY (id),
    CONSTRAINT uq_staff_role_history_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_role_history_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_role_history_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_role_history_actor FOREIGN KEY (institution_id, actor_user_id) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_role_history_account ON staff_role_history (institution_id, account_id, changed_at);
