-- V66: Configurable financial clearance policies, financial holds, payment plans,
-- semester registrations, examination sessions, and examination permits (CHECK2.md)

CREATE TABLE institution_clearance_policies (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    activity_type VARCHAR(30) NOT NULL,
    min_payment_percent DECIMAL(5,2) NOT NULL DEFAULT 100.00,
    allow_approved_payment_plan BOOLEAN NOT NULL DEFAULT TRUE,
    require_no_financial_hold BOOLEAN NOT NULL DEFAULT TRUE,
    min_attendance_percent DECIMAL(5,2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_inst_clearance_policies PRIMARY KEY (id),
    CONSTRAINT uq_inst_clearance_policy_act UNIQUE (institution_id, activity_type),
    CONSTRAINT fk_inst_clearance_pol_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE financial_holds (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    placed_by CHAR(36) NOT NULL,
    placed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    released_by CHAR(36),
    released_at TIMESTAMP NULL,
    release_note VARCHAR(500),
    CONSTRAINT pk_financial_holds PRIMARY KEY (id),
    CONSTRAINT fk_financial_holds_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_financial_holds_student ON financial_holds (institution_id, student_id, active);

CREATE TABLE student_payment_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    agreed_amount DECIMAL(14,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'UGX',
    instalments_count INT NOT NULL DEFAULT 2,
    next_due_on DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    approved_by CHAR(36),
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_student_payment_plans PRIMARY KEY (id),
    CONSTRAINT fk_payment_plans_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE financial_clearance_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36),
    activity_type VARCHAR(30) NOT NULL,
    total_assessed DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    total_paid DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    outstanding_balance DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(40) NOT NULL,
    evaluated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    evaluated_by CHAR(36),
    notes VARCHAR(500),
    CONSTRAINT pk_financial_clearance_records PRIMARY KEY (id),
    CONSTRAINT fk_fin_clearance_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_fin_clearance_student ON financial_clearance_records (institution_id, student_id, activity_type);

CREATE TABLE student_semester_registrations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    year_of_study INT NOT NULL DEFAULT 1,
    academic_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    financial_status VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    confirmation_reference VARCHAR(60) NOT NULL,
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by CHAR(36),
    CONSTRAINT pk_student_sem_registrations PRIMARY KEY (id),
    CONSTRAINT uq_student_sem_reg UNIQUE (institution_id, student_id, academic_period_id),
    CONSTRAINT fk_sem_reg_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE examination_sessions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_examination_sessions PRIMARY KEY (id),
    CONSTRAINT uq_exam_session_code UNIQUE (institution_id, code),
    CONSTRAINT fk_exam_session_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE examination_permits (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    session_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    permit_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    eligibility_status VARCHAR(40) NOT NULL,
    academic_status VARCHAR(40) NOT NULL,
    financial_status VARCHAR(40) NOT NULL,
    course_codes_csv VARCHAR(1000),
    reason VARCHAR(500),
    revoked_reason VARCHAR(500),
    issued_at TIMESTAMP NULL,
    revoked_at TIMESTAMP NULL,
    issued_by CHAR(36),
    CONSTRAINT pk_examination_permits PRIMARY KEY (id),
    CONSTRAINT uq_exam_permit_number UNIQUE (institution_id, permit_number),
    CONSTRAINT fk_exam_permit_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_exam_permit_session FOREIGN KEY (session_id) REFERENCES examination_sessions (id)
);
CREATE INDEX idx_exam_permits_session ON examination_permits (institution_id, session_id, student_id);
