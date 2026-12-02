CREATE TABLE assessment_components (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    weight DECIMAL(5,3) NOT NULL,
    maximum_score DECIMAL(7,3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_assessment_components PRIMARY KEY (id),
    CONSTRAINT uq_assessment_components_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_assessment_components_offering_code UNIQUE (institution_id, offering_id, code),
    CONSTRAINT fk_assessment_components_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_assessment_components_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id)
);

CREATE TABLE assessment_marks (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    component_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    score DECIMAL(7,3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    recorded_by CHAR(36),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP NULL,
    CONSTRAINT pk_assessment_marks PRIMARY KEY (id),
    CONSTRAINT uq_assessment_marks_entry UNIQUE (institution_id, component_id, student_id),
    CONSTRAINT fk_assessment_marks_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_assessment_marks_component FOREIGN KEY (institution_id, component_id)
        REFERENCES assessment_components (institution_id, id),
    CONSTRAINT fk_assessment_marks_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE TABLE course_results (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    grading_scale_id CHAR(36) NOT NULL,
    total_score DECIMAL(7,3) NOT NULL,
    grade VARCHAR(10) NOT NULL,
    grade_points DECIMAL(5,3),
    pass_status BOOLEAN NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    moderated_by CHAR(36),
    moderated_at TIMESTAMP NULL,
    approved_by CHAR(36),
    approved_at TIMESTAMP NULL,
    published_at TIMESTAMP NULL,
    CONSTRAINT pk_course_results PRIMARY KEY (id),
    CONSTRAINT uq_course_results_entry UNIQUE (institution_id, offering_id, student_id),
    CONSTRAINT fk_course_results_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_course_results_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_course_results_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_course_results_scale FOREIGN KEY (institution_id, grading_scale_id)
        REFERENCES grading_scales (institution_id, id)
);

CREATE TABLE result_corrections (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    course_result_id CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    previous_total DECIMAL(7,3) NOT NULL,
    new_total DECIMAL(7,3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_by CHAR(36),
    reviewed_by CHAR(36),
    reviewed_at TIMESTAMP NULL,
    review_note VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_result_corrections PRIMARY KEY (id),
    CONSTRAINT fk_result_corrections_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_result_corrections_result FOREIGN KEY (institution_id, course_result_id)
        REFERENCES course_results (institution_id, id)
);
