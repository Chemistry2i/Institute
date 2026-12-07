CREATE TABLE admission_education_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    education_level VARCHAR(10) NOT NULL,
    school_name VARCHAR(180) NOT NULL,
    centre_number VARCHAR(40) NOT NULL,
    candidate_number VARCHAR(40) NOT NULL,
    completion_year INT NOT NULL,
    CONSTRAINT pk_admission_education_records PRIMARY KEY (id),
    CONSTRAINT uq_admission_education_level UNIQUE (institution_id, application_id, education_level),
    CONSTRAINT uq_admission_education_id UNIQUE (institution_id, id),
    CONSTRAINT fk_admission_education_application
        FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id)
);

ALTER TABLE admission_academic_results
    ADD COLUMN education_record_id CHAR(36) NULL,
    ADD CONSTRAINT fk_admission_result_education_record
        FOREIGN KEY (institution_id, education_record_id) REFERENCES admission_education_records (institution_id, id);
