ALTER TABLE audit_events
    MODIFY COLUMN actor_user_id CHAR(36) NULL;

CREATE TABLE IF NOT EXISTS student_import_batches (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    source_file_name VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PREVIEWED',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    total_rows INT NOT NULL,
    valid_rows INT NOT NULL DEFAULT 0,
    created_rows INT NOT NULL DEFAULT 0,
    rejected_rows INT NOT NULL DEFAULT 0,
    failed_rows INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_student_import_batches PRIMARY KEY (id),
    CONSTRAINT uq_student_import_batches_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_student_import_batches_idempotency UNIQUE (institution_id, idempotency_key),
    CONSTRAINT fk_student_import_batches_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_import_batches_creator
        FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    INDEX ix_student_import_batches_queue (institution_id, created_at)
);

SET @tenant_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'student_import_batches'
      AND index_name = 'uq_student_import_batches_tenant'
);

SET @tenant_index_sql = IF(
    @tenant_index_exists = 0,
    'ALTER TABLE student_import_batches ADD UNIQUE INDEX uq_student_import_batches_tenant (institution_id, id)',
    'SELECT 1'
);

PREPARE add_tenant_index FROM @tenant_index_sql;
EXECUTE add_tenant_index;
DEALLOCATE PREPARE add_tenant_index;

SET @student_tenant_index_exists = (
    SELECT COUNT(DISTINCT first_column.index_name)
    FROM information_schema.statistics first_column
    JOIN information_schema.statistics second_column
      ON second_column.table_schema = first_column.table_schema
     AND second_column.table_name = first_column.table_name
     AND second_column.index_name = first_column.index_name
    WHERE first_column.table_schema = DATABASE()
      AND first_column.table_name = 'students'
      AND first_column.seq_in_index = 1
      AND first_column.column_name = 'institution_id'
      AND second_column.seq_in_index = 2
      AND second_column.column_name = 'id'
      AND first_column.non_unique = 0
);

SET @student_tenant_index_sql = IF(
    @student_tenant_index_exists = 0,
    'ALTER TABLE students ADD UNIQUE INDEX uq_students_institution_id (institution_id, id)',
    'SELECT 1'
);

PREPARE add_student_tenant_index FROM @student_tenant_index_sql;
EXECUTE add_student_tenant_index;
DEALLOCATE PREPARE add_student_tenant_index;

CREATE TABLE IF NOT EXISTS student_import_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    `row_number` INT NOT NULL,
    student_number VARCHAR(30) NULL,
    first_name VARCHAR(80) NULL,
    last_name VARCHAR(80) NULL,
    email VARCHAR(180) NULL,
    programme_code VARCHAR(20) NULL,
    admission_year INT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message VARCHAR(1000) NULL,
    student_id CHAR(36) NULL,
    CONSTRAINT pk_student_import_items PRIMARY KEY (id),
    CONSTRAINT uq_student_import_items_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_student_import_items_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_import_items_batch
        FOREIGN KEY (institution_id, batch_id)
        REFERENCES student_import_batches (institution_id, id),
    CONSTRAINT fk_student_import_items_student
        FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    INDEX ix_student_import_items_batch
        (institution_id, batch_id, `row_number`)
);