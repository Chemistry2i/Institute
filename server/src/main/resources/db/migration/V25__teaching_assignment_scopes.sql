CREATE TABLE tutor_group_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    group_code VARCHAR(40) NOT NULL,
    group_name VARCHAR(100) NOT NULL,
    tutor_account_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    assigned_by CHAR(36) NOT NULL,
    assigned_at TIMESTAMP NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    revoked_at TIMESTAMP NULL,
    CONSTRAINT pk_tutor_group_assignments PRIMARY KEY (id),
    CONSTRAINT uq_tutor_group_assignments_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_tutor_group_assignment
        UNIQUE (institution_id, group_code, tutor_account_id, student_id),
    CONSTRAINT fk_tutor_group_assignments_tutor
        FOREIGN KEY (institution_id, tutor_account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_tutor_group_assignments_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_tutor_group_assignments_assigner
        FOREIGN KEY (institution_id, assigned_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_tutor_group_assignments_tutor
    ON tutor_group_assignments (institution_id, tutor_account_id, active);
CREATE INDEX ix_tutor_group_assignments_student
    ON tutor_group_assignments (institution_id, student_id, active);
CREATE INDEX ix_tutor_group_assignments_group
    ON tutor_group_assignments (institution_id, group_code);
