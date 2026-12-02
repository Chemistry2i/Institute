INSERT INTO institutions (id, name, code, timezone, currency, active)
SELECT UUID(), 'Peculiar Metropolitan Institute', 'MMI', 'Africa/Kampala', 'UGX', TRUE
WHERE NOT EXISTS (SELECT 1 FROM institutions WHERE code = 'MMI');

SET @default_institution_id = (SELECT id FROM institutions WHERE code = 'MMI' LIMIT 1);

ALTER TABLE programmes ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE course_units ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE academic_periods ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE students ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE course_registrations ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE operational_records ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_applications ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_intakes ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE audit_events ADD COLUMN institution_id CHAR(36) NULL;

UPDATE programmes SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE course_units SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE academic_periods SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE students SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE course_registrations SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE operational_records SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE admission_applications SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE admission_intakes SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE audit_events SET institution_id = @default_institution_id WHERE institution_id IS NULL;
UPDATE user_accounts SET institution_id = @default_institution_id;

ALTER TABLE programmes MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE course_units MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE academic_periods MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE students MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE course_registrations MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE operational_records MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_applications MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_intakes MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE audit_events MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE user_accounts MODIFY institution_id CHAR(36) NOT NULL;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE programmes DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'programmes' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'code'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE course_units DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'course_units' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'code'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE academic_periods DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'academic_periods' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'academic_year,semester'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE students DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'students' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'student_number'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE students DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'students' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'email'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE admission_intakes DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'admission_intakes' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'name'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE operational_records DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'operational_records' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'module,reference'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

SET @drop_sql = (SELECT CONCAT('ALTER TABLE admission_applications DROP INDEX `', index_name, '`')
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'admission_applications' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'reference'
    LIMIT 1);
SET @drop_sql = IFNULL(@drop_sql, 'SELECT 1');
PREPARE drop_unique_index FROM @drop_sql;
EXECUTE drop_unique_index;
DEALLOCATE PREPARE drop_unique_index;

ALTER TABLE programmes ADD CONSTRAINT uq_programmes_institution_code UNIQUE (institution_id, code);
ALTER TABLE course_units ADD CONSTRAINT uq_course_units_institution_code UNIQUE (institution_id, code);
ALTER TABLE academic_periods ADD CONSTRAINT uq_academic_periods_institution_period UNIQUE (institution_id, academic_year, semester);
ALTER TABLE students ADD CONSTRAINT uq_students_institution_number UNIQUE (institution_id, student_number);
ALTER TABLE students ADD CONSTRAINT uq_students_institution_email UNIQUE (institution_id, email);
ALTER TABLE admission_intakes ADD CONSTRAINT uq_admission_intakes_institution_name UNIQUE (institution_id, name);
ALTER TABLE operational_records ADD CONSTRAINT uq_operational_records_institution_module_reference UNIQUE (institution_id, module, reference);
ALTER TABLE admission_applications ADD CONSTRAINT uq_admission_applications_institution_reference UNIQUE (institution_id, reference);

CREATE INDEX ix_programmes_institution ON programmes (institution_id);
CREATE INDEX ix_course_units_institution ON course_units (institution_id);
CREATE INDEX ix_academic_periods_institution ON academic_periods (institution_id);
CREATE INDEX ix_students_institution ON students (institution_id);
CREATE INDEX ix_course_registrations_institution ON course_registrations (institution_id);
CREATE INDEX ix_operational_records_institution ON operational_records (institution_id);
CREATE INDEX ix_admission_applications_institution ON admission_applications (institution_id);
CREATE INDEX ix_admission_intakes_institution ON admission_intakes (institution_id);
CREATE INDEX ix_audit_events_institution ON audit_events (institution_id);

ALTER TABLE programmes ADD CONSTRAINT fk_programmes_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE course_units ADD CONSTRAINT fk_course_units_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE academic_periods ADD CONSTRAINT fk_academic_periods_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE students ADD CONSTRAINT fk_students_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE course_registrations ADD CONSTRAINT fk_course_registrations_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE operational_records ADD CONSTRAINT fk_operational_records_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE admission_applications ADD CONSTRAINT fk_admission_applications_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE admission_intakes ADD CONSTRAINT fk_admission_intakes_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE audit_events ADD CONSTRAINT fk_audit_events_institution FOREIGN KEY (institution_id) REFERENCES institutions (id);
