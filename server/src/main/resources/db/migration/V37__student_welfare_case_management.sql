CREATE TABLE welfare_cases (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    category VARCHAR(24) NOT NULL,
    priority VARCHAR(16) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    student_description VARCHAR(3000) NOT NULL,
    internal_notes VARCHAR(6000) NOT NULL DEFAULT '',
    resolution_note VARCHAR(1200),
    assigned_staff_id CHAR(36),
    created_by CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_welfare_cases PRIMARY KEY (id),
    CONSTRAINT uq_welfare_cases_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_welfare_cases_reference UNIQUE (institution_id, reference),
    CONSTRAINT fk_welfare_cases_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_welfare_cases_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_welfare_cases_assigned_staff FOREIGN KEY (institution_id, assigned_staff_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_welfare_cases_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_welfare_cases_queue ON welfare_cases (institution_id, status, updated_at);
CREATE INDEX ix_welfare_cases_assigned ON welfare_cases (institution_id, assigned_staff_id, status);
CREATE INDEX ix_welfare_cases_student ON welfare_cases (institution_id, student_id, created_at);

CREATE TABLE welfare_appointments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    appointment_type VARCHAR(24) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    staff_account_id CHAR(36),
    student_note VARCHAR(1000) NOT NULL DEFAULT '',
    staff_note VARCHAR(1000) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'REQUESTED',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_welfare_appointments PRIMARY KEY (id),
    CONSTRAINT uq_welfare_appointments_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_welfare_appointments_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_welfare_appointments_case FOREIGN KEY (institution_id, case_id)
        REFERENCES welfare_cases (institution_id, id),
    CONSTRAINT fk_welfare_appointments_staff FOREIGN KEY (institution_id, staff_account_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_welfare_appointments_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_welfare_appointments_time CHECK (ends_at > starts_at)
);
CREATE INDEX ix_welfare_appointments_schedule ON welfare_appointments (institution_id, starts_at, status);
CREATE INDEX ix_welfare_appointments_case ON welfare_appointments (institution_id, case_id, starts_at);

CREATE TABLE welfare_referrals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    service_name VARCHAR(160) NOT NULL,
    reason VARCHAR(1200) NOT NULL,
    resolution_note VARCHAR(1200) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_welfare_referrals PRIMARY KEY (id),
    CONSTRAINT uq_welfare_referrals_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_welfare_referrals_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_welfare_referrals_case FOREIGN KEY (institution_id, case_id)
        REFERENCES welfare_cases (institution_id, id),
    CONSTRAINT fk_welfare_referrals_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_welfare_referrals_queue ON welfare_referrals (institution_id, status, created_at);
CREATE INDEX ix_welfare_referrals_case ON welfare_referrals (institution_id, case_id, created_at);

CREATE TABLE welfare_follow_ups (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1200) NOT NULL,
    due_on DATE,
    assigned_staff_id CHAR(36) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    completion_note VARCHAR(1200) NOT NULL DEFAULT '',
    completed_at TIMESTAMP,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_welfare_follow_ups PRIMARY KEY (id),
    CONSTRAINT uq_welfare_follow_ups_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_welfare_follow_ups_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_welfare_follow_ups_case FOREIGN KEY (institution_id, case_id)
        REFERENCES welfare_cases (institution_id, id),
    CONSTRAINT fk_welfare_follow_ups_assigned_staff FOREIGN KEY (institution_id, assigned_staff_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_welfare_follow_ups_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_welfare_follow_ups_queue ON welfare_follow_ups (institution_id, status, due_on);
CREATE INDEX ix_welfare_follow_ups_staff ON welfare_follow_ups (institution_id, assigned_staff_id, status);
CREATE INDEX ix_welfare_follow_ups_case ON welfare_follow_ups (institution_id, case_id, created_at);
