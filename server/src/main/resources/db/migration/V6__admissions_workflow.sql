CREATE TABLE admission_intakes (
    id CHAR(36) NOT NULL,
    name VARCHAR(80) NOT NULL,
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_admission_intakes PRIMARY KEY (id),
    CONSTRAINT uq_admission_intakes_name UNIQUE (name)
);

CREATE TABLE admission_intake_capacities (
    id CHAR(36) NOT NULL,
    intake_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    seat_capacity INT NOT NULL,
    CONSTRAINT pk_admission_intake_capacities PRIMARY KEY (id),
    CONSTRAINT uq_admission_intake_programme UNIQUE (intake_id, programme_id),
    CONSTRAINT fk_admission_intake_capacity_intake FOREIGN KEY (intake_id) REFERENCES admission_intakes (id),
    CONSTRAINT fk_admission_intake_capacity_programme FOREIGN KEY (programme_id) REFERENCES programmes (id)
);

CREATE TABLE admission_applications (
    id CHAR(36) NOT NULL,
    reference VARCHAR(30) NOT NULL,
    applicant_token_hash CHAR(64) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    middle_name VARCHAR(80),
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(30) NOT NULL,
    nationality VARCHAR(80) NOT NULL,
    district VARCHAR(100),
    location VARCHAR(180) NOT NULL,
    kin_first_name VARCHAR(80) NOT NULL,
    kin_middle_name VARCHAR(80),
    kin_last_name VARCHAR(80) NOT NULL,
    kin_relationship VARCHAR(40) NOT NULL,
    kin_phone VARCHAR(40) NOT NULL,
    kin_email VARCHAR(180),
    previous_institution VARCHAR(180) NOT NULL,
    qualification VARCHAR(120) NOT NULL,
    completion_year INT NOT NULL,
    intake VARCHAR(80) NOT NULL,
    study_mode VARCHAR(30) NOT NULL,
    stage VARCHAR(30) NOT NULL,
    identity_verified BOOLEAN NOT NULL DEFAULT FALSE,
    fees_cleared BOOLEAN NOT NULL DEFAULT FALSE,
    offered_choice_id CHAR(36),
    offer_expires_on DATE,
    student_id CHAR(36),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_admission_applications PRIMARY KEY (id),
    CONSTRAINT uq_admission_applications_reference UNIQUE (reference),
    CONSTRAINT fk_admission_applications_student FOREIGN KEY (student_id) REFERENCES students (id)
);

CREATE TABLE admission_programme_choices (
    id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    priority INT NOT NULL,
    CONSTRAINT pk_admission_programme_choices PRIMARY KEY (id),
    CONSTRAINT uq_admission_choice_priority UNIQUE (application_id, priority),
    CONSTRAINT uq_admission_choice_programme UNIQUE (application_id, programme_id),
    CONSTRAINT fk_admission_choice_application FOREIGN KEY (application_id) REFERENCES admission_applications (id),
    CONSTRAINT fk_admission_choice_programme FOREIGN KEY (programme_id) REFERENCES programmes (id)
);

ALTER TABLE admission_applications
    ADD CONSTRAINT fk_admission_applications_choice
    FOREIGN KEY (offered_choice_id) REFERENCES admission_programme_choices (id);

CREATE TABLE admission_academic_results (
    id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    subject VARCHAR(100) NOT NULL,
    grade VARCHAR(30) NOT NULL,
    examination_body VARCHAR(80) NOT NULL,
    CONSTRAINT pk_admission_academic_results PRIMARY KEY (id),
    CONSTRAINT fk_admission_result_application FOREIGN KEY (application_id) REFERENCES admission_applications (id)
);

CREATE TABLE admission_documents (
    id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    required BOOLEAN NOT NULL,
    file_name VARCHAR(255),
    storage_key VARCHAR(80),
    content_type VARCHAR(100),
    file_size BIGINT,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_admission_documents PRIMARY KEY (id),
    CONSTRAINT fk_admission_document_application FOREIGN KEY (application_id) REFERENCES admission_applications (id)
);

CREATE TABLE admission_history (
    id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    message VARCHAR(500) NOT NULL,
    stage VARCHAR(30) NOT NULL,
    actor_type VARCHAR(20) NOT NULL,
    actor_user_id CHAR(36),
    occurred_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_admission_history PRIMARY KEY (id),
    CONSTRAINT fk_admission_history_application FOREIGN KEY (application_id) REFERENCES admission_applications (id),
    CONSTRAINT fk_admission_history_actor FOREIGN KEY (actor_user_id) REFERENCES user_accounts (id)
);

CREATE INDEX ix_admission_applications_stage_intake ON admission_applications (stage, intake);
CREATE INDEX ix_admission_applications_created_at ON admission_applications (created_at);
CREATE INDEX ix_admission_applications_email ON admission_applications (email);
CREATE INDEX ix_admission_choices_programme ON admission_programme_choices (programme_id);
CREATE INDEX ix_admission_documents_application ON admission_documents (application_id);
CREATE INDEX ix_admission_history_application_time ON admission_history (application_id, occurred_at);
CREATE INDEX ix_admission_intake_capacity_programme ON admission_intake_capacities (programme_id);
