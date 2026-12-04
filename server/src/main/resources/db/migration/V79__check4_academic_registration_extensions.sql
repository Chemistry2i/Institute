ALTER TABLE course_prerequisites
    ADD COLUMN relationship_type VARCHAR(24) NOT NULL DEFAULT 'PREREQUISITE';

ALTER TABLE course_prerequisites
    DROP INDEX uq_course_prerequisites,
    ADD CONSTRAINT uq_course_prerequisites UNIQUE
        (institution_id, course_unit_id, prerequisite_course_id, relationship_type);

CREATE INDEX ix_course_prerequisites_type
    ON course_prerequisites (institution_id, course_unit_id, relationship_type);
