-- V120: CHECK5 student-workflow entities (results remarks, improvement plans, discontinuations,
-- supplementary examinations, disciplinary evidence/hearings/decisions, complaint
-- assignments/resolutions, student return requests). Tables were first created by
-- V88; CREATE TABLE IF NOT EXISTS carries the final entity shape, conditional ALTERs
-- add the genuinely new columns to pre-existing V88 tables (ddl validate is on).

CREATE TABLE IF NOT EXISTS results_remark_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NULL,
    course_unit_id CHAR(36) NULL,
    course_result_id CHAR(36) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    fee_amount DECIMAL(14,2) NULL,
    status VARCHAR(30) NOT NULL,
    decision_notes VARCHAR(500) NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_0_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'results_remark_requests'
               AND column_name = 'academic_period_id') = 0,
            'ADD COLUMN academic_period_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'results_remark_requests'
               AND column_name = 'course_unit_id') = 0,
            'ADD COLUMN course_unit_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'results_remark_requests'
               AND column_name = 'fee_amount') = 0,
            'ADD COLUMN fee_amount DECIMAL(14,2) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'results_remark_requests'
               AND column_name = 'decided_by') = 0,
            'ADD COLUMN decided_by CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'results_remark_requests'
               AND column_name = 'decided_at') = 0,
            'ADD COLUMN decided_at TIMESTAMP NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_0_sql = CONCAT('ALTER TABLE results_remark_requests ', @v120_0_changes);
PREPARE v120_0_stmt FROM @v120_0_sql;
EXECUTE v120_0_stmt;
DEALLOCATE PREPARE v120_0_stmt;

CREATE TABLE IF NOT EXISTS academic_improvement_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    probation_record_id CHAR(36) NULL,
    academic_period_id CHAR(36) NOT NULL,
    target_gpa DECIMAL(5,2) NULL,
    action_plan VARCHAR(2000) NOT NULL,
    targets VARCHAR(1000) NULL,
    mentor_id CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_1_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'academic_improvement_plans'
               AND column_name = 'probation_record_id') = 0,
            'ADD COLUMN probation_record_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'academic_improvement_plans'
               AND column_name = 'targets') = 0,
            'ADD COLUMN targets VARCHAR(1000) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'academic_improvement_plans'
               AND column_name = 'mentor_id') = 0,
            'ADD COLUMN mentor_id CHAR(36) NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_1_sql = CONCAT('ALTER TABLE academic_improvement_plans ', @v120_1_changes);
PREPARE v120_1_stmt FROM @v120_1_sql;
EXECUTE v120_1_stmt;
DEALLOCATE PREPARE v120_1_stmt;

CREATE TABLE IF NOT EXISTS discontinuation_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NULL,
    gpa DECIMAL(4,2) NULL,
    reason VARCHAR(1000) NOT NULL,
    effective_on DATE NULL,
    recommended_by CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    appeal_status VARCHAR(40) NULL,
    decided_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_2_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'academic_period_id') = 0,
            'ADD COLUMN academic_period_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'gpa') = 0,
            'ADD COLUMN gpa DECIMAL(4,2) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'recommended_by') = 0,
            'ADD COLUMN recommended_by CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'appeal_status') = 0,
            'ADD COLUMN appeal_status VARCHAR(40) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'decided_by') = 0,
            'ADD COLUMN decided_by CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'discontinuation_records'
               AND column_name = 'effective_on') > 0,
            'MODIFY COLUMN effective_on DATE NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_2_sql = CONCAT('ALTER TABLE discontinuation_records ', @v120_2_changes);
PREPARE v120_2_stmt FROM @v120_2_sql;
EXECUTE v120_2_stmt;
DEALLOCATE PREPARE v120_2_stmt;

CREATE TABLE IF NOT EXISTS supplementary_examinations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    examination_session_id CHAR(36) NULL,
    reason VARCHAR(1000) NULL,
    attempt_number INT NULL,
    fee_assessment_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    scheduled_date DATE NULL,
    venue VARCHAR(160) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_3_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'supplementary_examinations'
               AND column_name = 'examination_session_id') = 0,
            'ADD COLUMN examination_session_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'supplementary_examinations'
               AND column_name = 'reason') = 0,
            'ADD COLUMN reason VARCHAR(1000) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'supplementary_examinations'
               AND column_name = 'attempt_number') > 0,
            'MODIFY COLUMN attempt_number INT NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_3_sql = CONCAT('ALTER TABLE supplementary_examinations ', @v120_3_changes);
PREPARE v120_3_stmt FROM @v120_3_sql;
EXECUTE v120_3_stmt;
DEALLOCATE PREPARE v120_3_stmt;

CREATE TABLE IF NOT EXISTS disciplinary_evidence (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    evidence_type VARCHAR(80) NULL,
    description VARCHAR(1000) NOT NULL,
    document_url VARCHAR(1000) NULL,
    submitted_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_4_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_evidence'
               AND column_name = 'evidence_type') = 0,
            'ADD COLUMN evidence_type VARCHAR(80) NULL',
            NULL
        ),
        'MODIFY COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP'
);
SET @v120_4_sql = CONCAT('ALTER TABLE disciplinary_evidence ', @v120_4_changes);
PREPARE v120_4_stmt FROM @v120_4_sql;
EXECUTE v120_4_stmt;
DEALLOCATE PREPARE v120_4_stmt;

CREATE TABLE IF NOT EXISTS disciplinary_hearings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    hearing_at TIMESTAMP NOT NULL,
    venue VARCHAR(160) NULL,
    committee_members VARCHAR(1000) NULL,
    chairperson_id CHAR(36) NULL,
    notes VARCHAR(2000) NULL,
    outcome VARCHAR(500) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_5_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_hearings'
               AND column_name = 'venue') = 0,
            'ADD COLUMN venue VARCHAR(160) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_hearings'
               AND column_name = 'committee_members') = 0,
            'ADD COLUMN committee_members VARCHAR(1000) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_hearings'
               AND column_name = 'outcome') = 0,
            'ADD COLUMN outcome VARCHAR(500) NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_5_sql = CONCAT('ALTER TABLE disciplinary_hearings ', @v120_5_changes);
PREPARE v120_5_stmt FROM @v120_5_sql;
EXECUTE v120_5_stmt;
DEALLOCATE PREPARE v120_5_stmt;

CREATE TABLE IF NOT EXISTS disciplinary_decisions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    hearing_id CHAR(36) NULL,
    decision VARCHAR(1000) NOT NULL,
    sanction VARCHAR(1000) NULL,
    effective_on DATE NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    appeal_deadline DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_6_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_decisions'
               AND column_name = 'hearing_id') = 0,
            'ADD COLUMN hearing_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_decisions'
               AND column_name = 'decided_at') = 0,
            'ADD COLUMN decided_at TIMESTAMP NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'disciplinary_decisions'
               AND column_name = 'appeal_deadline') = 0,
            'ADD COLUMN appeal_deadline DATE NULL',
            NULL
        ),
        'MODIFY COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP'
);
SET @v120_6_sql = CONCAT('ALTER TABLE disciplinary_decisions ', @v120_6_changes);
PREPARE v120_6_stmt FROM @v120_6_sql;
EXECUTE v120_6_stmt;
DEALLOCATE PREPARE v120_6_stmt;

CREATE TABLE IF NOT EXISTS complaint_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    complaint_id CHAR(36) NOT NULL,
    assignee_id CHAR(36) NOT NULL,
    assigned_by CHAR(36) NULL,
    assigned_department VARCHAR(160) NULL,
    priority VARCHAR(40) NULL,
    due_on DATE NULL,
    due_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_7_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'complaint_assignments'
               AND column_name = 'assigned_department') = 0,
            'ADD COLUMN assigned_department VARCHAR(160) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'complaint_assignments'
               AND column_name = 'priority') = 0,
            'ADD COLUMN priority VARCHAR(40) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'complaint_assignments'
               AND column_name = 'due_at') = 0,
            'ADD COLUMN due_at TIMESTAMP NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_7_sql = CONCAT('ALTER TABLE complaint_assignments ', @v120_7_changes);
PREPARE v120_7_stmt FROM @v120_7_sql;
EXECUTE v120_7_stmt;
DEALLOCATE PREPARE v120_7_stmt;

CREATE TABLE IF NOT EXISTS complaint_resolutions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    complaint_id CHAR(36) NOT NULL,
    resolution_summary VARCHAR(2000) NOT NULL,
    resolved_by CHAR(36) NULL,
    student_feedback VARCHAR(1000) NULL,
    status VARCHAR(30) NOT NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_8_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'complaint_resolutions'
               AND column_name = 'student_feedback') = 0,
            'ADD COLUMN student_feedback VARCHAR(1000) NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_8_sql = CONCAT('ALTER TABLE complaint_resolutions ', @v120_8_changes);
PREPARE v120_8_stmt FROM @v120_8_sql;
EXECUTE v120_8_stmt;
DEALLOCATE PREPARE v120_8_stmt;

CREATE TABLE IF NOT EXISTS student_return_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    deferment_request_id CHAR(36) NULL,
    intended_period_id CHAR(36) NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    decided_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

SET @v120_9_changes = CONCAT_WS(', ',
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'student_return_requests'
               AND column_name = 'deferment_request_id') = 0,
            'ADD COLUMN deferment_request_id CHAR(36) NULL',
            NULL
        ),
        IF(
            (SELECT COUNT(*) FROM information_schema.columns
             WHERE table_schema = DATABASE()
               AND table_name = 'student_return_requests'
               AND column_name = 'decided_by') = 0,
            'ADD COLUMN decided_by CHAR(36) NULL',
            NULL
        ),
        'MODIFY COLUMN status VARCHAR(30) NOT NULL'
);
SET @v120_9_sql = CONCAT('ALTER TABLE student_return_requests ', @v120_9_changes);
PREPARE v120_9_stmt FROM @v120_9_sql;
EXECUTE v120_9_stmt;
DEALLOCATE PREPARE v120_9_stmt;
