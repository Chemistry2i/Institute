CREATE TABLE student_number_sequences (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    admission_year INT NOT NULL,
    last_issued_sequence BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_student_number_sequences PRIMARY KEY (id),
    CONSTRAINT uq_student_number_sequence_scope UNIQUE (institution_id, programme_id, admission_year),
    CONSTRAINT fk_student_number_sequence_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id)
);
