CREATE TABLE enterprise_alumni_profiles (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    graduation_year INTEGER NOT NULL,
    programme_name VARCHAR(200) NOT NULL,
    award_classification VARCHAR(80) NULL,
    employer VARCHAR(180) NULL,
    job_title VARCHAR(160) NULL,
    email VARCHAR(160) NULL,
    phone VARCHAR(60) NULL,
    mentorship_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_enterprise_alumni_profiles PRIMARY KEY (id),
    CONSTRAINT uq_enterprise_alumni_profiles_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_enterprise_alumni_profiles_student UNIQUE (institution_id, student_id),
    CONSTRAINT fk_enterprise_alumni_profiles_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_enterprise_alumni_profiles_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id)
);

CREATE INDEX ix_enterprise_alumni_profiles_graduation
    ON enterprise_alumni_profiles (institution_id, graduation_year);
