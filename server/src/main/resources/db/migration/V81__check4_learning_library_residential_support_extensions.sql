SET @v81_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'course_offerings' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE course_offerings ADD CONSTRAINT uq_course_offerings_tenant UNIQUE (institution_id, id)'
);
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

SET @v81_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'learning_assignments' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE learning_assignments ADD CONSTRAINT uq_learning_assignments_tenant_id UNIQUE (institution_id, id)'
);
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

SET @v81_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'learning_submissions' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE learning_submissions ADD CONSTRAINT uq_learning_submissions_tenant_id UNIQUE (institution_id, id)'
);
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

SET @v81_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'assessment_components' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE assessment_components ADD CONSTRAINT uq_assessment_components_tenant UNIQUE (institution_id, id)'
);
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

CREATE TABLE IF NOT EXISTS learning_quizzes (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    instructions VARCHAR(2000) NOT NULL DEFAULT '',
    opens_at TIMESTAMP NOT NULL,
    closes_at TIMESTAMP NOT NULL,
    time_limit_minutes INT NOT NULL,
    maximum_attempts INT NOT NULL DEFAULT 1,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_quizzes_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_quizzes_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_quizzes_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_learning_quizzes_window CHECK (closes_at > opens_at),
    CONSTRAINT ck_learning_quizzes_limits CHECK (time_limit_minutes > 0 AND maximum_attempts > 0)
);

CREATE TABLE IF NOT EXISTS learning_quiz_questions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    position_no INT NOT NULL,
    prompt VARCHAR(2000) NOT NULL,
    options_text TEXT NOT NULL,
    correct_answer VARCHAR(500) NOT NULL,
    points DECIMAL(8,2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_quiz_question_position (institution_id, quiz_id, position_no),
    UNIQUE KEY uq_learning_quiz_questions_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_quiz_questions_quiz FOREIGN KEY (institution_id, quiz_id)
        REFERENCES learning_quizzes (institution_id, id),
    CONSTRAINT ck_learning_quiz_question_points CHECK (points > 0)
);

CREATE TABLE IF NOT EXISTS learning_quiz_attempts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    attempt_number INT NOT NULL,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP NULL,
    score DECIMAL(8,2) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS',
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_quiz_attempt_number (institution_id, quiz_id, student_id, attempt_number),
    UNIQUE KEY uq_learning_quiz_attempts_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_quiz_attempts_quiz FOREIGN KEY (institution_id, quiz_id)
        REFERENCES learning_quizzes (institution_id, id),
    CONSTRAINT fk_learning_quiz_attempts_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_quiz_answers (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    attempt_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    response_text VARCHAR(1000) NOT NULL,
    awarded_points DECIMAL(8,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_quiz_answer (institution_id, attempt_id, question_id),
    CONSTRAINT fk_learning_quiz_answers_attempt FOREIGN KEY (institution_id, attempt_id)
        REFERENCES learning_quiz_attempts (institution_id, id),
    CONSTRAINT fk_learning_quiz_answers_question FOREIGN KEY (institution_id, question_id)
        REFERENCES learning_quiz_questions (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_rubric_criteria (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL,
    position_no INT NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000) NOT NULL DEFAULT '',
    maximum_points DECIMAL(8,2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_rubric_position (institution_id, assignment_id, position_no),
    UNIQUE KEY uq_learning_rubric_criteria_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_rubric_assignment FOREIGN KEY (institution_id, assignment_id)
        REFERENCES learning_assignments (institution_id, id),
    CONSTRAINT ck_learning_rubric_points CHECK (maximum_points > 0)
);

CREATE TABLE IF NOT EXISTS learning_rubric_scores (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    submission_id CHAR(36) NOT NULL,
    criterion_id CHAR(36) NOT NULL,
    points DECIMAL(8,2) NOT NULL,
    feedback VARCHAR(1000) NOT NULL DEFAULT '',
    graded_by CHAR(36) NOT NULL,
    graded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_rubric_score (institution_id, submission_id, criterion_id),
    CONSTRAINT fk_learning_rubric_score_submission FOREIGN KEY (institution_id, submission_id)
        REFERENCES learning_submissions (institution_id, id),
    CONSTRAINT fk_learning_rubric_score_criterion FOREIGN KEY (institution_id, criterion_id)
        REFERENCES learning_rubric_criteria (institution_id, id),
    CONSTRAINT fk_learning_rubric_score_grader FOREIGN KEY (institution_id, graded_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_forum_threads (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    locked BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_forum_threads_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_forum_threads_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_forum_threads_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_forum_posts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    thread_id CHAR(36) NOT NULL,
    parent_post_id CHAR(36) NULL,
    author_id CHAR(36) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    edited_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_forum_posts_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_forum_posts_thread FOREIGN KEY (institution_id, thread_id)
        REFERENCES learning_forum_threads (institution_id, id),
    CONSTRAINT fk_learning_forum_posts_parent FOREIGN KEY (institution_id, parent_post_id)
        REFERENCES learning_forum_posts (institution_id, id),
    CONSTRAINT fk_learning_forum_posts_author FOREIGN KEY (institution_id, author_id)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_announcements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    published_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by CHAR(36) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_announcements_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_announcements_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_announcements_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_read_receipts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    announcement_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    read_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_announcement_receipt (institution_id, announcement_id, student_id),
    CONSTRAINT fk_learning_receipt_announcement FOREIGN KEY (institution_id, announcement_id)
        REFERENCES learning_announcements (institution_id, id),
    CONSTRAINT fk_learning_receipt_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_plagiarism_reports (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    submission_id CHAR(36) NOT NULL,
    provider VARCHAR(80) NOT NULL,
    provider_reference VARCHAR(180) NULL,
    similarity_percent DECIMAL(5,2) NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_plagiarism_report_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_plagiarism_submission FOREIGN KEY (institution_id, submission_id)
        REFERENCES learning_submissions (institution_id, id),
    CONSTRAINT ck_learning_plagiarism_similarity CHECK (similarity_percent >= 0 AND similarity_percent <= 100)
);

CREATE TABLE IF NOT EXISTS learning_course_integrations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    integration_type VARCHAR(16) NOT NULL,
    title VARCHAR(180) NOT NULL,
    launch_url VARCHAR(1000) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    configuration_json VARCHAR(4000) NOT NULL DEFAULT '{}',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_integrations_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_integrations_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_integrations_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS learning_gradebook_mappings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    assessment_weight DECIMAL(5,3) NOT NULL,
    configured_by CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_gradebook_mapping (institution_id, offering_id),
    UNIQUE KEY uq_learning_gradebook_mappings_tenant_id (institution_id, id),
    CONSTRAINT fk_learning_gradebook_mapping_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_gradebook_mapping_configurator FOREIGN KEY (institution_id, configured_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_learning_gradebook_weight CHECK (assessment_weight > 0 AND assessment_weight <= 100)
);

CREATE TABLE IF NOT EXISTS learning_gradebook_sync_state (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    component_id CHAR(36) NOT NULL,
    last_synced_score DECIMAL(7,3) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_gradebook_sync_student (institution_id, offering_id, student_id),
    CONSTRAINT fk_learning_gradebook_sync_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_learning_gradebook_sync_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_learning_gradebook_sync_component FOREIGN KEY (institution_id, component_id)
        REFERENCES assessment_components (institution_id, id)
);

SET @v81_library_columns = CONCAT_WS(', ',
    IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'library_catalogue_items' AND column_name = 'edition') = 0, 'ADD COLUMN edition VARCHAR(100) NULL', NULL),
    IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'library_catalogue_items' AND column_name = 'metadata_source') = 0, 'ADD COLUMN metadata_source VARCHAR(80) NULL', NULL)
);
SET @v81_sql = IF(@v81_library_columns = '', 'SELECT 1', CONCAT('ALTER TABLE library_catalogue_items ', @v81_library_columns));
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

CREATE TABLE IF NOT EXISTS library_repository_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    title VARCHAR(240) NOT NULL,
    author VARCHAR(180) NOT NULL,
    abstract_text VARCHAR(4000) NOT NULL DEFAULT '',
    document_url VARCHAR(1000) NOT NULL,
    embargo_until DATE NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    submitted_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_library_repository_tenant_id (institution_id, id),
    CONSTRAINT fk_library_repository_submitter FOREIGN KEY (institution_id, submitted_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS accommodation_room_inspections (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    allocation_id CHAR(36) NOT NULL,
    inspection_type VARCHAR(16) NOT NULL,
    checklist_json MEDIUMTEXT NOT NULL,
    inspected_by CHAR(36) NOT NULL,
    inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_accommodation_inspections_tenant_id (institution_id, id),
    UNIQUE KEY uq_accommodation_inspection_type (institution_id, allocation_id, inspection_type),
    CONSTRAINT fk_accommodation_inspection_allocation FOREIGN KEY (institution_id, allocation_id)
        REFERENCES room_allocations (institution_id, id),
    CONSTRAINT fk_accommodation_inspection_staff FOREIGN KEY (institution_id, inspected_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS accommodation_damage_charges (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    allocation_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount DECIMAL(16,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
    billed_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_accommodation_damage_tenant_id (institution_id, id),
    CONSTRAINT fk_accommodation_damage_allocation FOREIGN KEY (institution_id, allocation_id)
        REFERENCES room_allocations (institution_id, id),
    CONSTRAINT fk_accommodation_damage_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_accommodation_damage_biller FOREIGN KEY (institution_id, billed_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_accommodation_damage_amount CHECK (amount > 0)
);

SET @v81_welfare_columns = CONCAT_WS(', ',
    IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'welfare_cases' AND column_name = 'escalation_count') = 0, 'ADD COLUMN escalation_count INT NOT NULL DEFAULT 0', NULL),
    IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'welfare_cases' AND column_name = 'last_escalated_at') = 0, 'ADD COLUMN last_escalated_at TIMESTAMP NULL', NULL)
);
SET @v81_sql = IF(@v81_welfare_columns = '', 'SELECT 1', CONCAT('ALTER TABLE welfare_cases ', @v81_welfare_columns));
PREPARE v81_stmt FROM @v81_sql;
EXECUTE v81_stmt;
DEALLOCATE PREPARE v81_stmt;

ALTER TABLE welfare_cases
    MODIFY COLUMN internal_notes TEXT NOT NULL DEFAULT ('');

ALTER TABLE welfare_cases
    MODIFY COLUMN student_description TEXT NOT NULL;

CREATE TABLE IF NOT EXISTS internship_supervisor_tokens (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    placement_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    supervisor_email VARCHAR(180) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_internship_supervisor_token_hash (token_hash),
    UNIQUE KEY uq_internship_supervisor_tokens_tenant_id (institution_id, id),
    CONSTRAINT fk_internship_supervisor_token_placement FOREIGN KEY (institution_id, placement_id)
        REFERENCES internship_placements (institution_id, id),
    CONSTRAINT fk_internship_supervisor_token_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE IF NOT EXISTS internship_employer_reviews (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    placement_id CHAR(36) NOT NULL,
    supervisor_email VARCHAR(180) NOT NULL,
    logbook_entry_id CHAR(36) NULL,
    evaluation_type VARCHAR(16) NOT NULL DEFAULT 'FINAL',
    review_slot VARCHAR(80) NOT NULL,
    evaluation_json MEDIUMTEXT NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_internship_employer_reviews_tenant_id (institution_id, id),
    UNIQUE KEY uq_internship_employer_review_slot (institution_id, placement_id, review_slot),
    CONSTRAINT fk_internship_employer_review_placement FOREIGN KEY (institution_id, placement_id)
        REFERENCES internship_placements (institution_id, id),
    CONSTRAINT fk_internship_employer_review_logbook FOREIGN KEY (institution_id, logbook_entry_id)
        REFERENCES internship_logbook_entries (institution_id, id)
);
