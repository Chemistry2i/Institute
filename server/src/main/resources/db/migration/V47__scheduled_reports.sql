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
