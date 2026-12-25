CREATE TABLE IF NOT EXISTS admission_application_drafts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    applicant_account_id CHAR(36) NOT NULL,
    intake VARCHAR(120),
    programme_name VARCHAR(200),
    current_step INT NOT NULL DEFAULT 1,
    payload_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_admission_draft_inst_account UNIQUE (institution_id, applicant_account_id)
);

SET @add_idx_drafts = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE()
       AND table_name = 'admission_application_drafts'
       AND index_name = 'idx_admission_drafts_institution') = 0,
    'CREATE INDEX idx_admission_drafts_institution ON admission_application_drafts (institution_id, updated_at DESC)',
    'SELECT 1'
);
PREPARE stmt_drafts FROM @add_idx_drafts;
EXECUTE stmt_drafts;
DEALLOCATE PREPARE stmt_drafts;
