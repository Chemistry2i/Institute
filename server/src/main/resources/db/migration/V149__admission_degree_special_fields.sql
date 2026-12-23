ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS degree_university VARCHAR(200),
  ADD COLUMN IF NOT EXISTS degree_title VARCHAR(200),
  ADD COLUMN IF NOT EXISTS degree_field VARCHAR(200),
  ADD COLUMN IF NOT EXISTS degree_graduation_year INT,
  ADD COLUMN IF NOT EXISTS degree_classification VARCHAR(80),
  ADD COLUMN IF NOT EXISTS special_scheme_category VARCHAR(120);
