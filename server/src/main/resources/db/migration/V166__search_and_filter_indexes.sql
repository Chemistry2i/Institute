-- Tenant-scoped composite indexes for the paginated student and admissions directory searches.

SET @add_idx_students_tenant_status = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'students' AND index_name = 'ix_students_tenant_status') = 0,
    'CREATE INDEX ix_students_tenant_status ON students (institution_id, status, student_number)',
    'SELECT 1'
);
PREPARE stmt_student_status FROM @add_idx_students_tenant_status; EXECUTE stmt_student_status; DEALLOCATE PREPARE stmt_student_status;

SET @add_idx_students_tenant_programme = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'students' AND index_name = 'ix_students_tenant_programme') = 0,
    'CREATE INDEX ix_students_tenant_programme ON students (institution_id, programme_id, admission_year, student_number)',
    'SELECT 1'
);
PREPARE stmt_student_programme FROM @add_idx_students_tenant_programme; EXECUTE stmt_student_programme; DEALLOCATE PREPARE stmt_student_programme;

SET @add_idx_students_tenant_campus = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'students' AND index_name = 'ix_students_tenant_campus') = 0,
    'CREATE INDEX ix_students_tenant_campus ON students (institution_id, campus_id, status, student_number)',
    'SELECT 1'
);
PREPARE stmt_student_campus FROM @add_idx_students_tenant_campus; EXECUTE stmt_student_campus; DEALLOCATE PREPARE stmt_student_campus;

SET @add_idx_admissions_tenant_created = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'admission_applications' AND index_name = 'ix_admission_apps_tenant_created') = 0,
    'CREATE INDEX ix_admission_apps_tenant_created ON admission_applications (institution_id, created_at)',
    'SELECT 1'
);
PREPARE stmt_admission_created FROM @add_idx_admissions_tenant_created; EXECUTE stmt_admission_created; DEALLOCATE PREPARE stmt_admission_created;

SET @add_idx_admissions_tenant_stage = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'admission_applications' AND index_name = 'ix_admission_apps_tenant_stage') = 0,
    'CREATE INDEX ix_admission_apps_tenant_stage ON admission_applications (institution_id, stage, created_at)',
    'SELECT 1'
);
PREPARE stmt_admission_stage FROM @add_idx_admissions_tenant_stage; EXECUTE stmt_admission_stage; DEALLOCATE PREPARE stmt_admission_stage;

SET @add_idx_admissions_tenant_intake = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'admission_applications' AND index_name = 'ix_admission_apps_tenant_intake') = 0,
    'CREATE INDEX ix_admission_apps_tenant_intake ON admission_applications (institution_id, intake, created_at)',
    'SELECT 1'
);
PREPARE stmt_admission_intake FROM @add_idx_admissions_tenant_intake; EXECUTE stmt_admission_intake; DEALLOCATE PREPARE stmt_admission_intake;
