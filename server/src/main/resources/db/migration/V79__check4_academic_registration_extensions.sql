SET @v79_sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'course_prerequisites' AND column_name = 'relationship_type') > 0,
    'SELECT 1',
    'ALTER TABLE course_prerequisites ADD COLUMN relationship_type VARCHAR(24) NOT NULL DEFAULT ''PREREQUISITE'''
);
PREPARE v79_stmt FROM @v79_sql;
EXECUTE v79_stmt;
DEALLOCATE PREPARE v79_stmt;

SET @v79_new_unique_exists = EXISTS(
    SELECT 1
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'course_prerequisites' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,course_unit_id,prerequisite_course_id,relationship_type'
);
SET @v79_old_unique_exists = EXISTS(
    SELECT 1
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'course_prerequisites' AND index_name = 'uq_course_prerequisites' AND non_unique = 0
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,course_unit_id,prerequisite_course_id'
);
SET @v79_sql = IF(
    @v79_old_unique_exists,
    IF(
        @v79_new_unique_exists,
        'ALTER TABLE course_prerequisites DROP INDEX uq_course_prerequisites',
        'ALTER TABLE course_prerequisites DROP INDEX uq_course_prerequisites, ADD CONSTRAINT uq_course_prerequisites UNIQUE (institution_id, course_unit_id, prerequisite_course_id, relationship_type)'
    ),
    IF(
        @v79_new_unique_exists,
        'SELECT 1',
        'ALTER TABLE course_prerequisites ADD CONSTRAINT uq_course_prerequisites UNIQUE (institution_id, course_unit_id, prerequisite_course_id, relationship_type)'
    )
);
PREPARE v79_stmt FROM @v79_sql;
EXECUTE v79_stmt;
DEALLOCATE PREPARE v79_stmt;

SET @v79_type_index_exists = EXISTS(
    SELECT 1
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'course_prerequisites' AND index_name = 'ix_course_prerequisites_type'
    GROUP BY index_name
    HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,course_unit_id,relationship_type'
);
SET @v79_type_index_named_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'course_prerequisites' AND index_name = 'ix_course_prerequisites_type'
);
SET @v79_sql = IF(
    @v79_type_index_exists,
    'SELECT 1',
    IF(
        @v79_type_index_named_exists > 0,
        'ALTER TABLE course_prerequisites DROP INDEX ix_course_prerequisites_type, ADD INDEX ix_course_prerequisites_type (institution_id, course_unit_id, relationship_type)',
        'CREATE INDEX ix_course_prerequisites_type ON course_prerequisites (institution_id, course_unit_id, relationship_type)'
    )
);
PREPARE v79_stmt FROM @v79_sql;
EXECUTE v79_stmt;
DEALLOCATE PREPARE v79_stmt;
