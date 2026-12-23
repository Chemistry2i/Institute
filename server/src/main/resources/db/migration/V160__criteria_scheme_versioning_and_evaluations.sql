ALTER TABLE admission_eligibility_criteria
  ADD COLUMN IF NOT EXISTS admission_scheme VARCHAR(60) NOT NULL DEFAULT 'UACE_DIRECT',
  ADD COLUMN IF NOT EXISTS minimum_mature_age INT NOT NULL DEFAULT 22,
  ADD COLUMN IF NOT EXISTS mature_exam_validity_years INT NOT NULL DEFAULT 2;

SET @drop_idx = IF(
  (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'admission_eligibility_criteria' AND index_name = 'uk_admission_criteria') > 0,
  'ALTER TABLE admission_eligibility_criteria DROP INDEX uk_admission_criteria',
  'SELECT 1'
);
PREPARE stmt FROM @drop_idx;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @add_idx = IF(
  (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'admission_eligibility_criteria' AND index_name = 'uk_admission_criteria_scheme_ver') = 0,
  'ALTER TABLE admission_eligibility_criteria ADD CONSTRAINT uk_admission_criteria_scheme_ver UNIQUE (institution_id, intake, programme_id, admission_scheme, version)',
  'SELECT 1'
);
PREPARE stmt2 FROM @add_idx;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;

CREATE TABLE IF NOT EXISTS application_evaluations (
  id UUID PRIMARY KEY,
  institution_id UUID NOT NULL,
  application_id UUID NOT NULL,
  programme_choice_id UUID NOT NULL,
  programme_name VARCHAR(200) NOT NULL,
  admission_scheme VARCHAR(60) NOT NULL DEFAULT 'UACE_DIRECT',
  eligibility_status VARCHAR(40) NOT NULL,
  score NUMERIC(8, 2),
  uce_status VARCHAR(40),
  uace_status VARCHAR(40),
  essentials_met BOOLEAN NOT NULL DEFAULT FALSE,
  a_level_weight NUMERIC(8, 2),
  o_level_weight NUMERIC(8, 2),
  scheme_adjustment NUMERIC(8, 2),
  criteria_version INT,
  summary_note VARCHAR(500),
  evaluated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
