ALTER TABLE audit_events
    ADD COLUMN client_ip VARCHAR(64) NULL,
    ADD COLUMN device_type VARCHAR(40) NULL,
    ADD COLUMN browser VARCHAR(80) NULL,
    ADD COLUMN operating_system VARCHAR(80) NULL,
    ADD COLUMN location VARCHAR(255) NULL,
    ADD COLUMN changes_json TEXT NULL;
