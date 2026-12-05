-- V76: Add coursework_mark and exam_mark columns to course_results so results track Coursework + Exam = Final Mark

SET @coursework_mark_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'course_results'
      AND column_name = 'coursework_mark'
);
SET @coursework_mark_ddl = IF(
    @coursework_mark_exists = 0,
    'ALTER TABLE course_results ADD COLUMN coursework_mark DECIMAL(7,3) NULL',
    'SELECT 1'
);
PREPARE coursework_mark_stmt FROM @coursework_mark_ddl;
EXECUTE coursework_mark_stmt;
DEALLOCATE PREPARE coursework_mark_stmt;

SET @exam_mark_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'course_results'
      AND column_name = 'exam_mark'
);
SET @exam_mark_ddl = IF(
    @exam_mark_exists = 0,
    'ALTER TABLE course_results ADD COLUMN exam_mark DECIMAL(7,3) NULL',
    'SELECT 1'
);
PREPARE exam_mark_stmt FROM @exam_mark_ddl;
EXECUTE exam_mark_stmt;
DEALLOCATE PREPARE exam_mark_stmt;
