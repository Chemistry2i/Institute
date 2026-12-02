CREATE TABLE tutor_support_followups (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    group_assignment_id CHAR(36) NOT NULL,
    tutor_account_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    subject VARCHAR(120) NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    due_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    completed_by CHAR(36) NULL,
    completed_at TIMESTAMP NULL,
    completion_note VARCHAR(1000) NULL,
    CONSTRAINT pk_tutor_support_followups PRIMARY KEY (id),
    CONSTRAINT uq_tutor_support_followups_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_tutor_support_followups_assignment
        FOREIGN KEY (institution_id, group_assignment_id)
        REFERENCES tutor_group_assignments (institution_id, id),
    CONSTRAINT fk_tutor_support_followups_tutor
        FOREIGN KEY (institution_id, tutor_account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_tutor_support_followups_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_tutor_support_followups_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_tutor_support_followups_completer
        FOREIGN KEY (institution_id, completed_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_tutor_support_followups_tutor
    ON tutor_support_followups (institution_id, tutor_account_id, status, created_at);
CREATE INDEX ix_tutor_support_followups_assignment
    ON tutor_support_followups (institution_id, group_assignment_id);
