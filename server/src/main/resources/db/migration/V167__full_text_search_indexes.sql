-- MySQL full-text indexes support token-based student, admissions, and programme search.

SET @add_ft_students = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'students' AND index_name = 'ft_students_directory_search') = 0,
    'ALTER TABLE students ADD FULLTEXT INDEX ft_students_directory_search (student_number, first_name, last_name, email)',
    'SELECT 1'
);
PREPARE stmt_ft_students FROM @add_ft_students; EXECUTE stmt_ft_students; DEALLOCATE PREPARE stmt_ft_students;

SET @add_ft_admissions = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'admission_applications' AND index_name = 'ft_admission_applications_search') = 0,
    'ALTER TABLE admission_applications ADD FULLTEXT INDEX ft_admission_applications_search (reference, first_name, last_name, email)',
    'SELECT 1'
);
PREPARE stmt_ft_admissions FROM @add_ft_admissions; EXECUTE stmt_ft_admissions; DEALLOCATE PREPARE stmt_ft_admissions;

SET @add_ft_programmes = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'programmes' AND index_name = 'ft_programmes_search') = 0,
    'ALTER TABLE programmes ADD FULLTEXT INDEX ft_programmes_search (code, name)',
    'SELECT 1'
);
PREPARE stmt_ft_programmes FROM @add_ft_programmes; EXECUTE stmt_ft_programmes; DEALLOCATE PREPARE stmt_ft_programmes;
