ALTER TABLE campuses
    ADD CONSTRAINT uq_campuses_institution_id UNIQUE (institution_id, id);

ALTER TABLE students
    ADD COLUMN campus_id CHAR(36) NULL,
    ADD CONSTRAINT fk_students_campus
        FOREIGN KEY (institution_id, campus_id) REFERENCES campuses (institution_id, id);
