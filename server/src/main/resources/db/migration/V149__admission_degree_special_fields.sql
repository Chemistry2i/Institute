ALTER TABLE admission_applications
  ADD COLUMN degree_university VARCHAR(200),
  ADD COLUMN degree_title VARCHAR(200),
  ADD COLUMN degree_field VARCHAR(200),
  ADD COLUMN degree_graduation_year INT,
  ADD COLUMN degree_classification VARCHAR(80),
  ADD COLUMN special_scheme_category VARCHAR(120);
