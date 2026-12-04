-- V77: CHECK4.md Enterprise Completion (GL Accounts, FX Rates, Recruitment ATS, LMS Assignments, Convocations, Alumni, Script Coding, Regulatory Exports)

CREATE TABLE IF NOT EXISTS gl_accounts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    account_code VARCHAR(40) NOT NULL,
    account_name VARCHAR(160) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    balance DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_gl_accounts_inst_code (institution_id, account_code)
);

CREATE TABLE IF NOT EXISTS fx_rates (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    base_currency VARCHAR(12) NOT NULL,
    quote_currency VARCHAR(12) NOT NULL,
    rate DECIMAL(14,6) NOT NULL,
    effective_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_fx_rates_inst (institution_id, base_currency, quote_currency)
);

CREATE TABLE IF NOT EXISTS job_postings (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    department VARCHAR(140) NOT NULL,
    employment_type VARCHAR(40) NOT NULL,
    closes_on DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_jobs_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS job_applicants (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    job_posting_id CHAR(36) NOT NULL,
    full_name VARCHAR(160) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(60) NULL,
    qualification VARCHAR(200) NOT NULL,
    interview_score INT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'APPLIED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_job_applicants_inst (institution_id, job_posting_id)
);

CREATE TABLE IF NOT EXISTS lms_assignments (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NULL,
    max_score DECIMAL(7,2) NOT NULL DEFAULT 100.00,
    due_at DATE NOT NULL,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_lms_assign_inst (institution_id, academic_period_id)
);

CREATE TABLE IF NOT EXISTS lms_submissions (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    submission_text VARCHAR(2000) NOT NULL,
    score DECIMAL(7,2) NULL,
    feedback VARCHAR(500) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_lms_sub_inst (institution_id, assignment_id)
);

CREATE TABLE IF NOT EXISTS convocation_events (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    ceremony_date DATE NOT NULL,
    venue VARCHAR(160) NOT NULL,
    gown_fee DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_convocation_inst (institution_id, ceremony_date)
);

CREATE TABLE IF NOT EXISTS alumni_profiles (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    graduation_year INT NOT NULL,
    programme_name VARCHAR(200) NOT NULL,
    award_classification VARCHAR(80) NULL,
    employer VARCHAR(180) NULL,
    job_title VARCHAR(160) NULL,
    email VARCHAR(160) NULL,
    phone VARCHAR(60) NULL,
    mentorship_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_alumni_inst (institution_id, graduation_year)
);

CREATE TABLE IF NOT EXISTS exam_script_codes (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    script_code VARCHAR(40) NOT NULL,
    anonymous_mark DECIMAL(7,2) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_script_code_inst (institution_id, script_code)
);

CREATE TABLE IF NOT EXISTS regulatory_exports (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    export_type VARCHAR(40) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    record_count INT NOT NULL DEFAULT 0,
    summary VARCHAR(600) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_reg_exports_inst (institution_id, export_type)
);
