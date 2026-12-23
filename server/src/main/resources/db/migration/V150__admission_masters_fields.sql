ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS masters_university VARCHAR(200),
  ADD COLUMN IF NOT EXISTS masters_degree_title VARCHAR(200),
  ADD COLUMN IF NOT EXISTS masters_field VARCHAR(200),
  ADD COLUMN IF NOT EXISTS masters_graduation_year INT,
  ADD COLUMN IF NOT EXISTS masters_classification VARCHAR(80),
  ADD COLUMN IF NOT EXISTS masters_cgpa NUMERIC(5,2);
