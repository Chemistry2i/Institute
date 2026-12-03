CREATE TABLE learning_resources (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    url VARCHAR(1000) NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_learning_resources PRIMARY KEY (id),
    CONSTRAINT uq_learning_resources_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_learning_resources_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_learning_resources_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_resources_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE learning_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    instructions VARCHAR(4000) NOT NULL,
    due_at TIMESTAMP NOT NULL,
    maximum_score DECIMAL(19,2) NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_learning_assignments PRIMARY KEY (id),
    CONSTRAINT uq_learning_assignments_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_learning_assignments_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_learning_assignments_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_assignments_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_learning_assignments_maximum_score CHECK (maximum_score > 0)
);

CREATE TABLE learning_submissions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    response_text VARCHAR(8000) NOT NULL,
    response_url VARCHAR(1000),
    submitted_at TIMESTAMP NOT NULL,
    late BOOLEAN NOT NULL DEFAULT FALSE,
    score DECIMAL(19,2),
    feedback VARCHAR(2000),
    graded_by CHAR(36),
    graded_at TIMESTAMP,
    CONSTRAINT pk_learning_submissions PRIMARY KEY (id),
    CONSTRAINT uq_learning_submissions_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_learning_submissions_student UNIQUE (institution_id, assignment_id, student_id),
    CONSTRAINT fk_learning_submissions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_learning_submissions_assignment FOREIGN KEY (institution_id, assignment_id)
        REFERENCES learning_assignments (institution_id, id),
    CONSTRAINT fk_learning_submissions_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_learning_submissions_grader FOREIGN KEY (institution_id, graded_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_learning_submissions_score CHECK (score IS NULL OR score >= 0)
);

CREATE INDEX ix_learning_resources_offering
    ON learning_resources (institution_id, offering_id, published, created_at);
CREATE INDEX ix_learning_assignments_offering
    ON learning_assignments (institution_id, offering_id, published, due_at);
CREATE INDEX ix_learning_submissions_assignment
    ON learning_submissions (institution_id, assignment_id, submitted_at);
