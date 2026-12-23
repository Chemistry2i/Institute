ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS intl_country VARCHAR(80),
  ADD COLUMN IF NOT EXISTS intl_qualification_system VARCHAR(120),
  ADD COLUMN IF NOT EXISTS intl_qualification_name VARCHAR(200),
  ADD COLUMN IF NOT EXISTS intl_awarding_body VARCHAR(200),
  ADD COLUMN IF NOT EXISTS intl_examination_year INT;
