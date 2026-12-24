ALTER TABLE admission_applications
  ADD COLUMN hec_institution VARCHAR(200),
  ADD COLUMN hec_title VARCHAR(200),
  ADD COLUMN hec_classification VARCHAR(80),
  ADD COLUMN hec_completion_year INT;
