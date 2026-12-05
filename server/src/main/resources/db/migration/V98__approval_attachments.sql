ALTER TABLE approval_instances
    ADD CONSTRAINT uq_approval_instances_tenant_id UNIQUE (institution_id, id);

CREATE TABLE approval_attachments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    instance_id CHAR(36) NOT NULL,
    uploaded_by CHAR(36) NOT NULL,
    storage_key VARCHAR(100) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL,
    public_id VARCHAR(255) NULL,
    resource_type VARCHAR(20) NULL,
    format VARCHAR(20) NULL,
    storage_version BIGINT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_approval_attachments PRIMARY KEY (id),
    CONSTRAINT uq_approval_attachments_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_approval_attachments_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_approval_attachments_instance
        FOREIGN KEY (institution_id, instance_id) REFERENCES approval_instances (institution_id, id),
    CONSTRAINT fk_approval_attachments_uploader
        FOREIGN KEY (institution_id, uploaded_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_approval_attachments_instance
    ON approval_attachments (institution_id, instance_id, uploaded_at);
