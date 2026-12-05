CREATE TABLE external_examiner_marksheet_signoffs (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    grant_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    decision VARCHAR(24) NOT NULL,
    note VARCHAR(1000) NOT NULL,
    examiner_name VARCHAR(150) NOT NULL,
    signed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_external_marksheet_signoff
        UNIQUE (institution_id, grant_id, course_unit_id),
    CONSTRAINT fk_external_marksheet_grant
        FOREIGN KEY (institution_id, grant_id)
        REFERENCES external_examiner_grants (institution_id, id),
    CONSTRAINT fk_external_marksheet_course
        FOREIGN KEY (institution_id, course_unit_id)
        REFERENCES course_units (institution_id, id)
);
