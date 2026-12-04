CREATE TABLE staff_import_batches (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    source_file_name VARCHAR(255) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PREVIEWED',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    total_rows INT NOT NULL,
    valid_rows INT NOT NULL DEFAULT 0,
    created_rows INT NOT NULL DEFAULT 0,
    rejected_rows INT NOT NULL DEFAULT 0,
    failed_rows INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_staff_import_batches PRIMARY KEY (id),
    CONSTRAINT uq_staff_import_batches_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_staff_import_batches_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_staff_import_batches_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_import_batches_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_import_batches_queue ON staff_import_batches (institution_id, created_at);

CREATE TABLE staff_import_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    `row_number` INT NOT NULL,
    employee_number VARCHAR(30) NULL,
    first_name VARCHAR(80) NULL,
    last_name VARCHAR(80) NULL,
    email VARCHAR(180) NULL,
    job_title VARCHAR(100) NULL,
    employment_type VARCHAR(30) NULL,
    start_date DATE NULL,
    phone VARCHAR(40) NULL,
    role_names VARCHAR(1000) NULL,
    academic_unit_code VARCHAR(24) NULL,
    academic_unit_id CHAR(36) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message VARCHAR(1000) NULL,
    staff_account_id CHAR(36) NULL,
    CONSTRAINT pk_staff_import_items PRIMARY KEY (id),
    CONSTRAINT uq_staff_import_items_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_staff_import_items_row UNIQUE (institution_id, batch_id, `row_number`),
    CONSTRAINT fk_staff_import_items_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_import_items_batch FOREIGN KEY (institution_id, batch_id)
        REFERENCES staff_import_batches (institution_id, id),
    CONSTRAINT fk_staff_import_items_academic_unit FOREIGN KEY (institution_id, academic_unit_id)
        REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_staff_import_items_account FOREIGN KEY (institution_id, staff_account_id)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_import_items_batch ON staff_import_items (institution_id, batch_id, `row_number`);
