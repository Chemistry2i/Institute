SET @user_accounts_tenant_index_exists = (
    SELECT COUNT(DISTINCT first_column.index_name)
    FROM information_schema.statistics first_column
    JOIN information_schema.statistics second_column
      ON second_column.table_schema = first_column.table_schema
     AND second_column.table_name = first_column.table_name
     AND second_column.index_name = first_column.index_name
    WHERE first_column.table_schema = DATABASE()
      AND first_column.table_name = 'user_accounts'
      AND first_column.seq_in_index = 1
      AND first_column.column_name = 'institution_id'
      AND second_column.seq_in_index = 2
      AND second_column.column_name = 'id'
      AND first_column.non_unique = 0
);

SET @user_accounts_tenant_index_sql = IF(
    @user_accounts_tenant_index_exists = 0,
    'ALTER TABLE user_accounts ADD UNIQUE INDEX uq_user_accounts_institution_id (institution_id, id)',
    'SELECT 1'
);

PREPARE add_user_accounts_tenant_index FROM @user_accounts_tenant_index_sql;
EXECUTE add_user_accounts_tenant_index;
DEALLOCATE PREPARE add_user_accounts_tenant_index;

CREATE TABLE report_schedules (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    report_type VARCHAR(30) NOT NULL,
    filters_json VARCHAR(2000) NOT NULL,
    recipients_json VARCHAR(2000) NOT NULL,
    frequency VARCHAR(20) NOT NULL,
    file_format VARCHAR(10) NOT NULL,
    next_run_at TIMESTAMP NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_run_at TIMESTAMP NULL,
    last_error VARCHAR(1000) NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_report_schedules PRIMARY KEY (id),
    CONSTRAINT uq_report_schedules_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_report_schedules_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_report_schedules_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_report_schedules_type CHECK (report_type IN (
        'FINANCE', 'ACADEMIC_OUTCOMES', 'REGISTRATION', 'ATTENDANCE', 'ADMISSIONS',
        'STAFF_WORKLOAD', 'LIBRARY_CLEARANCE')),
    CONSTRAINT ck_report_schedules_frequency CHECK (frequency IN ('DAILY', 'WEEKLY', 'MONTHLY')),
    CONSTRAINT ck_report_schedules_format CHECK (file_format IN ('CSV', 'PDF'))
);
CREATE INDEX ix_report_schedules_due ON report_schedules (active, next_run_at);
CREATE INDEX ix_report_schedules_tenant ON report_schedules (institution_id, next_run_at);
