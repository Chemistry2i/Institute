CREATE TABLE campuses (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(200),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_campuses PRIMARY KEY (id),
    CONSTRAINT uq_campuses_institution_code UNIQUE (institution_id, code),
    CONSTRAINT fk_campuses_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX ix_campuses_institution_active ON campuses (institution_id, active);

CREATE TABLE curriculum_versions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    academic_year VARCHAR(9) NOT NULL,
    status VARCHAR(20) NOT NULL,
    locked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_curriculum_versions PRIMARY KEY (id),
    CONSTRAINT uq_curriculum_versions_tenant_code UNIQUE (institution_id, code),
    CONSTRAINT uq_curriculum_versions_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_curriculum_versions_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_curriculum_versions_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id),
    INDEX ix_curriculum_versions_programme_status (programme_id, status)
);

CREATE TABLE curriculum_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    curriculum_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    year_level INT NOT NULL,
    semester VARCHAR(20) NOT NULL,
    requirement_type VARCHAR(20) NOT NULL,
    CONSTRAINT pk_curriculum_items PRIMARY KEY (id),
    CONSTRAINT uq_curriculum_items_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_curriculum_items_course UNIQUE (institution_id, curriculum_id, course_unit_id),
    CONSTRAINT fk_curriculum_items_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_curriculum_items_curriculum FOREIGN KEY (institution_id, curriculum_id)
        REFERENCES curriculum_versions (institution_id, id),
    CONSTRAINT fk_curriculum_items_course FOREIGN KEY (institution_id, course_unit_id)
        REFERENCES course_units (institution_id, id)
);

CREATE TABLE course_prerequisites (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    prerequisite_course_id CHAR(36) NOT NULL,
    CONSTRAINT pk_course_prerequisites PRIMARY KEY (id),
    CONSTRAINT uq_course_prerequisites UNIQUE (institution_id, course_unit_id, prerequisite_course_id),
    CONSTRAINT fk_course_prerequisites_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_course_prerequisites_course FOREIGN KEY (institution_id, course_unit_id)
        REFERENCES course_units (institution_id, id),
    CONSTRAINT fk_course_prerequisites_prerequisite FOREIGN KEY (institution_id, prerequisite_course_id)
        REFERENCES course_units (institution_id, id)
);

CREATE TABLE grading_scales (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    award_level VARCHAR(40) NOT NULL,
    scale_type VARCHAR(30) NOT NULL,
    minimum_score DECIMAL(7,3) NOT NULL,
    maximum_score DECIMAL(7,3) NOT NULL,
    pass_mark DECIMAL(7,3) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_grading_scales PRIMARY KEY (id),
    CONSTRAINT uq_grading_scales_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_grading_scales_tenant_code UNIQUE (institution_id, code),
    CONSTRAINT fk_grading_scales_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE grade_bands (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    grading_scale_id CHAR(36) NOT NULL,
    grade VARCHAR(10) NOT NULL,
    minimum_score DECIMAL(7,3) NOT NULL,
    maximum_score DECIMAL(7,3) NOT NULL,
    grade_points DECIMAL(5,3) NULL,
    pass_grade BOOLEAN NOT NULL,
    CONSTRAINT pk_grade_bands PRIMARY KEY (id),
    CONSTRAINT uq_grade_bands_tenant_scale_grade UNIQUE (institution_id, grading_scale_id, grade),
    CONSTRAINT fk_grade_bands_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_grade_bands_scale FOREIGN KEY (institution_id, grading_scale_id)
        REFERENCES grading_scales (institution_id, id)
);
