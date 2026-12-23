ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS diploma_institution VARCHAR(200),
  ADD COLUMN IF NOT EXISTS diploma_title VARCHAR(200),
  ADD COLUMN IF NOT EXISTS diploma_classification VARCHAR(80),
  ADD COLUMN IF NOT EXISTS diploma_completion_year INT;
