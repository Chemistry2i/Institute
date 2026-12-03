CREATE TABLE scholarship_programs (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(180) NOT NULL,
    sponsor_name VARCHAR(180) NOT NULL,
    currency CHAR(3) NOT NULL,
    committed_amount DECIMAL(19,2) NOT NULL,
    maximum_award_amount DECIMAL(19,2) NOT NULL,
    eligibility_criteria VARCHAR(2000) NOT NULL,
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_scholarship_programs PRIMARY KEY (id),
    CONSTRAINT uq_scholarship_programs_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_scholarship_programs_code UNIQUE (institution_id, code),
    CONSTRAINT fk_scholarship_programs_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_scholarship_programs_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_scholarship_program_budget CHECK (committed_amount > 0),
    CONSTRAINT ck_scholarship_program_max_award CHECK (maximum_award_amount > 0 AND maximum_award_amount <= committed_amount),
    CONSTRAINT ck_scholarship_program_dates CHECK (closes_on >= opens_on)
);

CREATE TABLE scholarship_applications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    program_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    requested_amount DECIMAL(19,2) NOT NULL,
    personal_statement VARCHAR(2000) NOT NULL,
    renewal_of_application_id CHAR(36) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    approved_amount DECIMAL(19,2) NULL,
    decision_note VARCHAR(1000) NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    CONSTRAINT pk_scholarship_applications PRIMARY KEY (id),
    CONSTRAINT uq_scholarship_applications_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_scholarship_applications_reference UNIQUE (institution_id, reference),
    CONSTRAINT uq_scholarship_applications_period UNIQUE (institution_id, program_id, student_id, academic_period_id),
    CONSTRAINT fk_scholarship_applications_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_scholarship_applications_program FOREIGN KEY (institution_id, program_id)
        REFERENCES scholarship_programs (institution_id, id),
    CONSTRAINT fk_scholarship_applications_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_scholarship_applications_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_scholarship_applications_renewal FOREIGN KEY (institution_id, renewal_of_application_id)
        REFERENCES scholarship_applications (institution_id, id),
    CONSTRAINT fk_scholarship_applications_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_scholarship_applications_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_scholarship_applications_decider FOREIGN KEY (institution_id, decided_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_scholarship_application_requested_amount CHECK (requested_amount > 0),
    CONSTRAINT ck_scholarship_application_approved_amount CHECK (approved_amount IS NULL OR approved_amount > 0)
);

CREATE INDEX ix_scholarship_programs_active ON scholarship_programs (institution_id, active, opens_on);
CREATE INDEX ix_scholarship_applications_queue ON scholarship_applications (institution_id, status, created_at);
CREATE INDEX ix_scholarship_applications_student ON scholarship_applications (institution_id, student_id, academic_period_id);
