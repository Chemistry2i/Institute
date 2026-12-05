CREATE TABLE learning_integration_attendance (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    integration_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    event_reference VARCHAR(180) NOT NULL,
    attended_minutes INT NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_integration_attendance_event
        (institution_id, integration_id, student_id, event_reference),
    CONSTRAINT fk_learning_integration_attendance_integration
        FOREIGN KEY (institution_id, integration_id)
        REFERENCES learning_course_integrations (institution_id, id),
    CONSTRAINT fk_learning_integration_attendance_student
        FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT ck_learning_integration_attendance_minutes CHECK (attended_minutes > 0)
);

CREATE TABLE learning_scorm_sessions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    integration_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    lesson_status VARCHAR(16) NOT NULL DEFAULT 'incomplete',
    score DECIMAL(5,2) NULL,
    suspend_data MEDIUMTEXT NULL,
    total_time VARCHAR(32) NOT NULL DEFAULT '0000:00:00.00',
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    last_accessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_scorm_session_token (token_hash),
    CONSTRAINT fk_learning_scorm_session_integration
        FOREIGN KEY (institution_id, integration_id)
        REFERENCES learning_course_integrations (institution_id, id),
    CONSTRAINT fk_learning_scorm_session_student
        FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT ck_learning_scorm_session_score CHECK (score IS NULL OR (score >= 0 AND score <= 100))
);

CREATE TABLE learning_integration_launch_tickets (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    integration_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_learning_integration_launch_ticket_hash (token_hash),
    CONSTRAINT fk_learning_integration_launch_ticket_integration
        FOREIGN KEY (institution_id, integration_id)
        REFERENCES learning_course_integrations (institution_id, id),
    CONSTRAINT fk_learning_integration_launch_ticket_student
        FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

ALTER TABLE library_repository_items
    MODIFY COLUMN document_url VARCHAR(1000) NULL,
    ADD COLUMN storage_key VARCHAR(120) NULL,
    ADD COLUMN stored_file_name VARCHAR(255) NULL,
    ADD COLUMN content_type VARCHAR(120) NULL,
    ADD COLUMN file_size BIGINT NULL,
    ADD COLUMN cloudinary_public_id VARCHAR(255) NULL,
    ADD COLUMN cloudinary_resource_type VARCHAR(32) NULL,
    ADD COLUMN cloudinary_format VARCHAR(32) NULL,
    ADD COLUMN cloudinary_version BIGINT NULL;
