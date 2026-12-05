ALTER TABLE retention_policies
    DROP CHECK ck_retention_policies_resource,
    ADD CONSTRAINT ck_retention_policies_resource
        CHECK (resource_type IN ('AUDIT_EVENTS', 'JOB_APPLICANT_PII'));

ALTER TABLE retention_approval_requests
    ADD COLUMN resource_type_snapshot VARCHAR(40) NOT NULL DEFAULT 'AUDIT_EVENTS';

ALTER TABLE job_applicants
    ADD COLUMN converted_staff_account_id CHAR(36) NULL,
    ADD COLUMN converted_at TIMESTAMP NULL,
    ADD UNIQUE KEY uq_job_applicants_staff_conversion (institution_id, converted_staff_account_id);

ALTER TABLE programme_accreditations
    ADD COLUMN recommendations VARCHAR(2000) NOT NULL DEFAULT '';

ALTER TABLE quality_improvement_actions
    ADD COLUMN source_type VARCHAR(40) NOT NULL DEFAULT 'FINDING',
    ADD COLUMN source_reference_id CHAR(36) NULL,
    ADD COLUMN source_description VARCHAR(2000) NOT NULL DEFAULT '',
    ADD COLUMN evidence_reference VARCHAR(1000) NOT NULL DEFAULT '',
    ADD INDEX ix_quality_actions_source (institution_id, source_type, source_reference_id);
