ALTER TABLE admission_applications
  ADD COLUMN diploma_institution VARCHAR(200),
  ADD COLUMN diploma_title VARCHAR(200),
  ADD COLUMN diploma_classification VARCHAR(80),
  ADD COLUMN diploma_completion_year INT;
