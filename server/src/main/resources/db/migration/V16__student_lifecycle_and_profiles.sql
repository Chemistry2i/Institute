ALTER TABLE students
    ADD COLUMN phone VARCHAR(40) NULL,
    ADD COLUMN date_of_birth DATE NULL,
    ADD COLUMN gender VARCHAR(40) NULL,
    ADD COLUMN postal_address VARCHAR(300) NULL,
    ADD COLUMN next_of_kin_name VARCHAR(250) NULL,
    ADD COLUMN next_of_kin_relationship VARCHAR(40) NULL,
    ADD COLUMN next_of_kin_phone VARCHAR(40) NULL,
    ADD COLUMN next_of_kin_email VARCHAR(180) NULL;

CREATE TABLE student_lifecycle_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    target_programme_id CHAR(36) NULL,
    effective_on DATE NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(100) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    reviewed_by CHAR(36) NULL,
    decision_note VARCHAR(1000) NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP NULL,
    CONSTRAINT pk_student_lifecycle_requests PRIMARY KEY (id),
    CONSTRAINT uq_student_lifecycle_requests_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_student_lifecycle_requests_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_student_lifecycle_requests_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_lifecycle_requests_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_student_lifecycle_requests_programme FOREIGN KEY (institution_id, target_programme_id) REFERENCES programmes (institution_id, id),
    CONSTRAINT fk_student_lifecycle_requests_requester FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_student_lifecycle_requests_reviewer FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_student_lifecycle_requests_queue ON student_lifecycle_requests (institution_id, status, requested_at);
CREATE INDEX ix_student_lifecycle_requests_student ON student_lifecycle_requests (institution_id, student_id, requested_at);

CREATE TABLE student_status_history (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    previous_status VARCHAR(20) NULL,
    new_status VARCHAR(20) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    lifecycle_request_id CHAR(36) NULL,
    actor_user_id CHAR(36) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_student_status_history PRIMARY KEY (id),
    CONSTRAINT uq_student_status_history_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_student_status_history_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_status_history_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_student_status_history_request FOREIGN KEY (institution_id, lifecycle_request_id) REFERENCES student_lifecycle_requests (institution_id, id),
    CONSTRAINT fk_student_status_history_actor FOREIGN KEY (institution_id, actor_user_id) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_student_status_history_student ON student_status_history (institution_id, student_id, changed_at);
