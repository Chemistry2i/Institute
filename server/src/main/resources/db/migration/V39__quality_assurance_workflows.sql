CREATE TABLE quality_surveys (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    survey_type VARCHAR(24) NOT NULL,
    course_offering_id CHAR(36),
    programme_id CHAR(36),
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    created_by CHAR(36) NOT NULL,
    opened_at TIMESTAMP,
    published_at TIMESTAMP,
    closed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_surveys PRIMARY KEY (id),
    CONSTRAINT uq_quality_surveys_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_quality_surveys_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_surveys_offering FOREIGN KEY (institution_id, course_offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_quality_surveys_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id),
    CONSTRAINT fk_quality_surveys_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_quality_surveys_status ON quality_surveys (institution_id, status, opens_on);

CREATE TABLE quality_survey_questions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    survey_id CHAR(36) NOT NULL,
    sort_order INTEGER NOT NULL,
    prompt VARCHAR(500) NOT NULL,
    question_type VARCHAR(12) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_survey_questions PRIMARY KEY (id),
    CONSTRAINT uq_quality_survey_questions_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_quality_survey_questions_order UNIQUE (institution_id, survey_id, sort_order),
    CONSTRAINT fk_quality_survey_questions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_survey_questions_survey FOREIGN KEY (institution_id, survey_id)
        REFERENCES quality_surveys (institution_id, id)
);
CREATE INDEX ix_quality_survey_questions_survey ON quality_survey_questions (institution_id, survey_id, sort_order);

CREATE TABLE quality_survey_responses (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    survey_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_survey_responses PRIMARY KEY (id),
    CONSTRAINT uq_quality_survey_responses_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_quality_survey_responses_participant UNIQUE (institution_id, survey_id, student_id),
    CONSTRAINT fk_quality_survey_responses_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_survey_responses_survey FOREIGN KEY (institution_id, survey_id)
        REFERENCES quality_surveys (institution_id, id),
    CONSTRAINT fk_quality_survey_responses_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);
CREATE INDEX ix_quality_survey_responses_survey ON quality_survey_responses (institution_id, survey_id, submitted_at);

CREATE TABLE quality_survey_answers (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    response_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    answer_text VARCHAR(1500) NOT NULL,
    CONSTRAINT pk_quality_survey_answers PRIMARY KEY (id),
    CONSTRAINT uq_quality_survey_answers_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_quality_survey_answers_question UNIQUE (institution_id, response_id, question_id),
    CONSTRAINT fk_quality_survey_answers_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_survey_answers_response FOREIGN KEY (institution_id, response_id)
        REFERENCES quality_survey_responses (institution_id, id),
    CONSTRAINT fk_quality_survey_answers_question FOREIGN KEY (institution_id, question_id)
        REFERENCES quality_survey_questions (institution_id, id)
);
CREATE INDEX ix_quality_survey_answers_question ON quality_survey_answers (institution_id, question_id);

CREATE TABLE quality_programme_reviews (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    title VARCHAR(180) NOT NULL,
    due_on DATE NOT NULL,
    lead_staff_id CHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    self_study_summary VARCHAR(5000) NOT NULL DEFAULT '',
    strengths VARCHAR(3000) NOT NULL DEFAULT '',
    areas_for_improvement VARCHAR(3000) NOT NULL DEFAULT '',
    recommendations VARCHAR(3000) NOT NULL DEFAULT '',
    decision_note VARCHAR(1200) NOT NULL DEFAULT '',
    created_by CHAR(36) NOT NULL,
    reviewed_by CHAR(36),
    submitted_at TIMESTAMP,
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_programme_reviews PRIMARY KEY (id),
    CONSTRAINT uq_quality_programme_reviews_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_quality_programme_reviews_year UNIQUE (institution_id, programme_id, academic_year),
    CONSTRAINT fk_quality_programme_reviews_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_programme_reviews_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id),
    CONSTRAINT fk_quality_programme_reviews_lead FOREIGN KEY (institution_id, lead_staff_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_quality_programme_reviews_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_quality_programme_reviews_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_quality_programme_reviews_due ON quality_programme_reviews (institution_id, due_on, status);

CREATE TABLE quality_review_evidence (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    review_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1200) NOT NULL,
    evidence_reference VARCHAR(500) NOT NULL,
    added_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_review_evidence PRIMARY KEY (id),
    CONSTRAINT uq_quality_review_evidence_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_quality_review_evidence_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_review_evidence_review FOREIGN KEY (institution_id, review_id)
        REFERENCES quality_programme_reviews (institution_id, id),
    CONSTRAINT fk_quality_review_evidence_creator FOREIGN KEY (institution_id, added_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_quality_review_evidence_review ON quality_review_evidence (institution_id, review_id, created_at);

CREATE TABLE quality_improvement_actions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    review_id CHAR(36),
    title VARCHAR(180) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    owner_staff_id CHAR(36) NOT NULL,
    due_on DATE NOT NULL,
    priority VARCHAR(12) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    progress_note VARCHAR(2000) NOT NULL DEFAULT '',
    verification_note VARCHAR(1200) NOT NULL DEFAULT '',
    created_by CHAR(36) NOT NULL,
    verified_by CHAR(36),
    verified_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_quality_improvement_actions PRIMARY KEY (id),
    CONSTRAINT uq_quality_improvement_actions_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_quality_improvement_actions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_quality_improvement_actions_review FOREIGN KEY (institution_id, review_id)
        REFERENCES quality_programme_reviews (institution_id, id),
    CONSTRAINT fk_quality_improvement_actions_owner FOREIGN KEY (institution_id, owner_staff_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_quality_improvement_actions_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_quality_improvement_actions_verifier FOREIGN KEY (institution_id, verified_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_quality_improvement_actions_due ON quality_improvement_actions (institution_id, due_on, status);
