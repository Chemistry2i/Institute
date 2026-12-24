ALTER TABLE admission_applications
  ADD COLUMN masters_university VARCHAR(200),
  ADD COLUMN masters_degree_title VARCHAR(200),
  ADD COLUMN masters_field VARCHAR(200),
  ADD COLUMN masters_graduation_year INT,
  ADD COLUMN masters_classification VARCHAR(80),
  ADD COLUMN masters_cgpa NUMERIC(5,2);
