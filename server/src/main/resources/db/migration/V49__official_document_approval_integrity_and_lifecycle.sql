CREATE TABLE document_branding_assets (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    storage_key VARCHAR(80) NOT NULL,
    storage_url VARCHAR(2048),
    cloudinary_public_id VARCHAR(512),
    cloudinary_resource_type VARCHAR(20),
    cloudinary_format VARCHAR(20),
    cloudinary_version BIGINT,
    content_type VARCHAR(40) NOT NULL,
    sha256_hash CHAR(64) NOT NULL,
    file_size BIGINT NOT NULL,
    uploaded_by CHAR(36),
    uploaded_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_document_branding_assets PRIMARY KEY (id),
    CONSTRAINT uq_document_branding_assets_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_document_branding_assets_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_document_branding_assets_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_document_branding_assets_actor FOREIGN KEY (institution_id, uploaded_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_document_branding_assets_uploaded
    ON document_branding_assets (institution_id, uploaded_at);

ALTER TABLE document_templates
    ADD COLUMN logo_asset_id CHAR(36) NULL,
    ADD COLUMN submitted_by CHAR(36) NULL,
    ADD COLUMN submitted_at TIMESTAMP NULL,
    ADD COLUMN decided_by CHAR(36) NULL,
    ADD COLUMN decided_at TIMESTAMP NULL,
    ADD COLUMN decision_note VARCHAR(1000) NULL,
    ADD CONSTRAINT fk_document_templates_logo_asset
        FOREIGN KEY (institution_id, logo_asset_id) REFERENCES document_branding_assets (institution_id, id),
    ADD CONSTRAINT fk_document_templates_submitted_by
        FOREIGN KEY (institution_id, submitted_by) REFERENCES user_accounts (institution_id, id),
    ADD CONSTRAINT fk_document_templates_decided_by
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id);

SET @issued_documents_tenant_index_exists = (
    SELECT COUNT(DISTINCT first_column.index_name)
    FROM information_schema.statistics first_column
    JOIN information_schema.statistics second_column
      ON second_column.table_schema = first_column.table_schema
     AND second_column.table_name = first_column.table_name
     AND second_column.index_name = first_column.index_name
    WHERE first_column.table_schema = DATABASE()
      AND first_column.table_name = 'issued_documents'
      AND first_column.seq_in_index = 1
      AND first_column.column_name = 'institution_id'
      AND second_column.seq_in_index = 2
      AND second_column.column_name = 'id'
      AND first_column.non_unique = 0
);

SET @issued_documents_tenant_index_sql = IF(
    @issued_documents_tenant_index_exists = 0,
    'ALTER TABLE issued_documents ADD UNIQUE INDEX uq_issued_documents_institution_id (institution_id, id)',
    'SELECT 1'
);

PREPARE add_issued_documents_tenant_index FROM @issued_documents_tenant_index_sql;
EXECUTE add_issued_documents_tenant_index;
DEALLOCATE PREPARE add_issued_documents_tenant_index;

ALTER TABLE issued_documents
    ADD COLUMN template_name_snapshot VARCHAR(120) NULL,
    ADD COLUMN document_title_snapshot VARCHAR(160) NULL,
    ADD COLUMN institution_name_snapshot VARCHAR(180) NULL,
    ADD COLUMN template_version_snapshot INT NULL,
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN revoked_at TIMESTAMP NULL,
    ADD COLUMN revoked_by CHAR(36) NULL,
    ADD COLUMN revocation_reason VARCHAR(1000) NULL,
    ADD COLUMN reissued_from_id CHAR(36) NULL,
    ADD COLUMN reissued_document_id CHAR(36) NULL,
    ADD CONSTRAINT fk_issued_documents_revoked_by
        FOREIGN KEY (institution_id, revoked_by) REFERENCES user_accounts (institution_id, id),
    ADD CONSTRAINT fk_issued_documents_reissued_from
        FOREIGN KEY (institution_id, reissued_from_id) REFERENCES issued_documents (institution_id, id),
    ADD CONSTRAINT fk_issued_documents_reissued_document
        FOREIGN KEY (institution_id, reissued_document_id) REFERENCES issued_documents (institution_id, id),
    ADD CONSTRAINT uq_issued_documents_reissued_document UNIQUE (institution_id, reissued_document_id);

UPDATE issued_documents issued
JOIN document_templates template
  ON template.institution_id = issued.institution_id
 AND template.id = issued.template_id
SET issued.template_name_snapshot = template.name,
    issued.document_title_snapshot = template.document_title,
    issued.institution_name_snapshot = template.institution_name,
    issued.template_version_snapshot = template.version;

CREATE INDEX ix_issued_documents_status ON issued_documents (institution_id, status, issued_at);
