-- V125: add ResearchProgressReport entity columns missing from legacy research_progress_reports table
-- (V124 generation missed this table: V122 defined multiple columns per line).
SET @sql = (SELECT IF(COUNT(*)=0,'ALTER TABLE research_progress_reports ADD COLUMN project_id CHAR(36) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='research_progress_reports' AND COLUMN_NAME='project_id');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = (SELECT IF(COUNT(*)=0,'ALTER TABLE research_progress_reports ADD COLUMN reported_by CHAR(36) NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='research_progress_reports' AND COLUMN_NAME='reported_by');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = (SELECT IF(COUNT(*)=0,'ALTER TABLE research_progress_reports ADD COLUMN progress_summary VARCHAR(4000) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='research_progress_reports' AND COLUMN_NAME='progress_summary');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = (SELECT IF(COUNT(*)=0,'ALTER TABLE research_progress_reports ADD COLUMN percentage_complete INT NOT NULL DEFAULT 0','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='research_progress_reports' AND COLUMN_NAME='percentage_complete');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = (SELECT IF(COUNT(*)=0,'ALTER TABLE research_progress_reports ADD COLUMN report_date DATE NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='research_progress_reports' AND COLUMN_NAME='report_date');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
