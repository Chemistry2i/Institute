ALTER TABLE retention_policies
    DROP CHECK ck_retention_policies_resource,
    ADD CONSTRAINT ck_retention_policies_resource
        CHECK (resource_type IN (
            'AUDIT_EVENTS',
            'JOB_APPLICANT_PII',
            'NOTIFICATION_DELIVERIES',
            'INTEGRATION_LOGS'
        ));

CREATE INDEX ix_fx_rates_exact_lookup
    ON fx_rates (institution_id, base_currency, quote_currency, effective_date);
