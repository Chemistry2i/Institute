CREATE TABLE IF NOT EXISTS application_audit_logs (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    action VARCHAR(120) NOT NULL,
    actor VARCHAR(120),
    details VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
