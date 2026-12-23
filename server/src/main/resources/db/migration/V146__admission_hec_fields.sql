ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS hec_institution VARCHAR(200),
  ADD COLUMN IF NOT EXISTS hec_title VARCHAR(200),
  ADD COLUMN IF NOT EXISTS hec_classification VARCHAR(80),
  ADD COLUMN IF NOT EXISTS hec_completion_year INT;
