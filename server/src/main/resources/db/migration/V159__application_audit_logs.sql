CREATE TABLE IF NOT EXISTS application_audit_logs (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    application_id UUID NOT NULL,
    action VARCHAR(120) NOT NULL,
    actor VARCHAR(120),
    details VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
