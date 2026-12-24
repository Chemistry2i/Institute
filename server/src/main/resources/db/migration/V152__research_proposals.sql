CREATE TABLE IF NOT EXISTS research_proposals (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    title VARCHAR(300) NOT NULL,
    research_area VARCHAR(200),
    concept_summary VARCHAR(4000),
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

SET @rp_app_id = IF(
  (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'research_proposals' AND column_name = 'application_id') = 0,
  'ALTER TABLE research_proposals ADD COLUMN application_id CHAR(36) NULL',
  'SELECT 1'
);
PREPARE stmt_rp_1 FROM @rp_app_id;
EXECUTE stmt_rp_1;
DEALLOCATE PREPARE stmt_rp_1;

SET @rp_area = IF(
  (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'research_proposals' AND column_name = 'research_area') = 0,
  'ALTER TABLE research_proposals ADD COLUMN research_area VARCHAR(200) NULL',
  'SELECT 1'
);
PREPARE stmt_rp_2 FROM @rp_area;
EXECUTE stmt_rp_2;
DEALLOCATE PREPARE stmt_rp_2;

SET @rp_summary = IF(
  (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'research_proposals' AND column_name = 'concept_summary') = 0,
  'ALTER TABLE research_proposals ADD COLUMN concept_summary VARCHAR(4000) NULL',
  'SELECT 1'
);
PREPARE stmt_rp_3 FROM @rp_summary;
EXECUTE stmt_rp_3;
DEALLOCATE PREPARE stmt_rp_3;

SET @rp_updated = IF(
  (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'research_proposals' AND column_name = 'updated_at') = 0,
  'ALTER TABLE research_proposals ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP',
  'SELECT 1'
);
PREPARE stmt_rp_4 FROM @rp_updated;
EXECUTE stmt_rp_4;
DEALLOCATE PREPARE stmt_rp_4;
