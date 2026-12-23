ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS mature_exam_body VARCHAR(120),
  ADD COLUMN IF NOT EXISTS mature_exam_year INT,
  ADD COLUMN IF NOT EXISTS mature_exam_score NUMERIC(8,2),
  ADD COLUMN IF NOT EXISTS mature_pass_mark NUMERIC(8,2);
