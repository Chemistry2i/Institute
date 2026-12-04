-- V72: CHECK3.md High-Priority Student Academic, Exam Operations, and Welfare Workflows

CREATE TABLE IF NOT EXISTS programme_change_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    from_programme_id CHAR(36) NOT NULL,
    to_programme_id CHAR(36) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    academic_eligibility_notes VARCHAR(500) NULL,
    credit_transfer_notes VARCHAR(500) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_prog_change_inst_status (institution_id, status),
    KEY idx_prog_change_student (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS course_add_drop_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    action_type VARCHAR(20) NOT NULL,
    reason VARCHAR(600) NOT NULL,
    prerequisite_checked BOOLEAN NOT NULL DEFAULT FALSE,
    credit_limit_checked BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_add_drop_inst_status (institution_id, status),
    KEY idx_add_drop_student (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS credit_transfer_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    previous_institution VARCHAR(200) NOT NULL,
    previous_programme VARCHAR(200) NOT NULL,
    previous_course_code VARCHAR(80) NOT NULL,
    previous_course_title VARCHAR(200) NOT NULL,
    previous_grade VARCHAR(20) NOT NULL,
    credits_requested INT NOT NULL,
    target_course_unit_id CHAR(36) NOT NULL,
    exemption_reference VARCHAR(60) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_credit_transfer_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS retake_registrations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    exam_type VARCHAR(30) NOT NULL,
    attempt_number INT NOT NULL DEFAULT 2,
    fee_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(40) NOT NULL DEFAULT 'REGISTERED',
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_retake_inst (institution_id, academic_period_id)
);

CREATE TABLE IF NOT EXISTS special_examination_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    reason VARCHAR(800) NOT NULL,
    supporting_reference VARCHAR(255) NULL,
    scheduled_date DATE NULL,
    venue VARCHAR(160) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_special_exam_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS results_appeals (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    appeal_reference VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    original_grade VARCHAR(20) NOT NULL,
    amended_grade VARCHAR(20) NULL,
    reason VARCHAR(800) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_results_appeal_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS student_deferment_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    expected_return_period VARCHAR(80) NULL,
    reason VARCHAR(800) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_deferment_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS student_disciplinary_cases (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    case_reference VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    category VARCHAR(80) NOT NULL,
    incident_date DATE NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    hearing_date DATE NULL,
    outcome VARCHAR(500) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'OPEN',
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_disciplinary_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS student_complaints (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    ticket_reference VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    category VARCHAR(80) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    description VARCHAR(1200) NOT NULL,
    assigned_unit VARCHAR(120) NULL,
    resolution_notes VARCHAR(800) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_complaints_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS examination_papers (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    moderation_notes VARCHAR(600) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    submitted_by CHAR(36) NULL,
    approved_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_papers_inst (institution_id, academic_period_id)
);

CREATE TABLE IF NOT EXISTS examination_timetables (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    exam_date DATE NOT NULL,
    start_time VARCHAR(20) NOT NULL,
    end_time VARCHAR(20) NOT NULL,
    venue VARCHAR(160) NOT NULL,
    invigilator_name VARCHAR(160) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_tt_inst (institution_id, academic_period_id)
);
