-- V76: Add coursework_mark and exam_mark columns to course_results so results track Coursework + Exam = Final Mark

ALTER TABLE course_results
    ADD COLUMN IF NOT EXISTS coursework_mark DECIMAL(7,3) NULL,
    ADD COLUMN IF NOT EXISTS exam_mark DECIMAL(7,3) NULL;
