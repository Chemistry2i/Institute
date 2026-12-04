-- V69: Fee categories, student fee assessments, payment plan instalments,
-- enrolment verification checklist, proof of enrolment, and registration requirements

CREATE TABLE fee_categories (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(300),
    compulsory BOOLEAN NOT NULL DEFAULT TRUE,
    recurring BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_fee_categories PRIMARY KEY (id),
    CONSTRAINT uq_fee_categories_code UNIQUE (institution_id, code),
    CONSTRAINT fk_fee_categories_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE student_fee_assessments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    year_of_study INT NOT NULL DEFAULT 1,
    tuition_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    compulsory_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    optional_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    previous_balance DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    discount_or_scholarship DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    total_assessed DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    currency CHAR(3) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'ASSESSED',
    assessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assessed_by CHAR(36),
    CONSTRAINT pk_student_fee_assessments PRIMARY KEY (id),
    CONSTRAINT fk_fee_assessments_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_fee_assessments_student ON student_fee_assessments (institution_id, student_id, academic_period_id);

CREATE TABLE payment_plan_instalments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payment_plan_id CHAR(36) NOT NULL,
    instalment_number INT NOT NULL,
    due_on DATE NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    paid_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    paid_at TIMESTAMP NULL,
    CONSTRAINT pk_payment_plan_instalments PRIMARY KEY (id),
    CONSTRAINT fk_plan_instalments_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_plan_instalments_plan FOREIGN KEY (payment_plan_id) REFERENCES student_payment_plans (id)
);

CREATE TABLE enrolment_verifications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    offer_accepted BOOLEAN NOT NULL DEFAULT TRUE,
    identity_verified BOOLEAN NOT NULL DEFAULT FALSE,
    documents_verified BOOLEAN NOT NULL DEFAULT FALSE,
    student_number_assigned BOOLEAN NOT NULL DEFAULT TRUE,
    enrolment_approved BOOLEAN NOT NULL DEFAULT FALSE,
    initial_finance_cleared BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    verified_by CHAR(36),
    verified_at TIMESTAMP NULL,
    notes VARCHAR(500),
    CONSTRAINT pk_enrolment_verifications PRIMARY KEY (id),
    CONSTRAINT uq_enrolment_verif_student UNIQUE (institution_id, student_id),
    CONSTRAINT fk_enrolment_verif_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE proof_of_enrolment_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    enrolment_verification_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500),
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36),
    CONSTRAINT pk_proof_of_enrolment PRIMARY KEY (id),
    CONSTRAINT uq_poe_doc_number UNIQUE (institution_id, document_number),
    CONSTRAINT fk_poe_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_poe_verif FOREIGN KEY (enrolment_verification_id) REFERENCES enrolment_verifications (id)
);

CREATE TABLE registration_requirements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    require_active_student BOOLEAN NOT NULL DEFAULT TRUE,
    require_enrolment_verified BOOLEAN NOT NULL DEFAULT FALSE,
    require_financial_clearance BOOLEAN NOT NULL DEFAULT TRUE,
    late_registration_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    registration_deadline DATE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_registration_requirements PRIMARY KEY (id),
    CONSTRAINT uq_reg_req_period UNIQUE (institution_id, academic_period_id),
    CONSTRAINT fk_reg_req_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
