ALTER TABLE admission_applications
  ADD COLUMN mature_exam_body VARCHAR(120),
  ADD COLUMN mature_exam_year INT,
  ADD COLUMN mature_exam_score NUMERIC(8,2),
  ADD COLUMN mature_pass_mark NUMERIC(8,2);
