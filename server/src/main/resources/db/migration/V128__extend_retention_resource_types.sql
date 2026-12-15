-- V128: extend retention resource types with alumni PII, welfare case notes, and LTI launches

ALTER TABLE retention_policies
    DROP CHECK ck_retention_policies_resource,
    ADD CONSTRAINT ck_retention_policies_resource
        CHECK (resource_type IN (
            'AUDIT_EVENTS',
            'JOB_APPLICANT_PII',
            'NOTIFICATION_DELIVERIES',
            'INTEGRATION_LOGS',
            'ALUMNI_PII',
            'WELFARE_CASE_NOTES',
            'LTI_LAUNCHES'
        ));
