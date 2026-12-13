-- V117: Add optional nullable campus_id to academic_units, course_offerings, admission_intakes, and admission_applications

ALTER TABLE academic_units
    ADD COLUMN IF NOT EXISTS campus_id CHAR(36) NULL,
    ADD INDEX IF NOT EXISTS idx_academic_units_campus (institution_id, campus_id);

ALTER TABLE course_offerings
    ADD COLUMN IF NOT EXISTS campus_id CHAR(36) NULL,
    ADD INDEX IF NOT EXISTS idx_course_offerings_campus (institution_id, campus_id);

ALTER TABLE admission_intakes
    ADD COLUMN IF NOT EXISTS campus_id CHAR(36) NULL,
    ADD INDEX IF NOT EXISTS idx_admission_intakes_campus (institution_id, campus_id);

ALTER TABLE admission_applications
    ADD COLUMN IF NOT EXISTS campus_id CHAR(36) NULL,
    ADD INDEX IF NOT EXISTS idx_admission_apps_campus (institution_id, campus_id);
