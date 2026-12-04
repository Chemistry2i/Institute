-- V74: Create tables for document and finance domain entities so Hibernate ddl-auto=validate succeeds

CREATE TABLE IF NOT EXISTS generated_documents (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    template_id CHAR(36) NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    academic_period_id CHAR(36) NULL,
    reference_id CHAR(36) NULL,
    reference_type VARCHAR(60) NULL,
    issued_by CHAR(36) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    revoked_at TIMESTAMP NULL,
    revoked_by CHAR(36) NULL,
    storage_key VARCHAR(80) NULL,
    storage_url VARCHAR(2048) NULL,
    cloudinary_public_id VARCHAR(512) NULL,
    cloudinary_resource_type VARCHAR(20) NULL,
    cloudinary_format VARCHAR(20) NULL,
    cloudinary_version BIGINT NULL,
    sha256_hash VARCHAR(64) NULL,
    file_size BIGINT NULL,
    KEY idx_gen_docs_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS course_registration_slips (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    course_registration_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    course_code VARCHAR(30) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    credit_units INT NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_reg_slips_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS academic_transcripts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    academic_period_start_id CHAR(36) NOT NULL,
    academic_period_end_id CHAR(36) NOT NULL,
    cumulative_gpa DECIMAL(5,2) NULL,
    total_credits_earned INT NULL,
    transcript_type VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_acad_transcripts_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS results_slips (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    examination_session_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    semester_gpa DECIMAL(5,2) NULL,
    cumulative_gpa DECIMAL(5,2) NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_results_slips_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS completion_letters (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    completion_date DATE NOT NULL,
    award_classification VARCHAR(60) NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_completion_letters_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS graduation_clearances (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    graduation_candidate_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    clearance_type VARCHAR(40) NOT NULL,
    financial_clearance BOOLEAN NOT NULL DEFAULT FALSE,
    academic_clearance BOOLEAN NOT NULL DEFAULT FALSE,
    library_clearance BOOLEAN NOT NULL DEFAULT FALSE,
    other_clearances_csv VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_grad_clearances_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS registration_confirmations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    registration_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    registration_type VARCHAR(40) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NULL,
    year_of_study INT NULL,
    course_units_csv VARCHAR(2000) NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_reg_confirmations_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS bursaries (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(180) NOT NULL,
    description VARCHAR(1000) NULL,
    currency VARCHAR(3) NOT NULL,
    award_amount DECIMAL(19,2) NOT NULL,
    eligibility_criteria VARCHAR(2000) NULL,
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_bursaries_inst_code (institution_id, code)
);

CREATE TABLE IF NOT EXISTS fee_discounts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    fee_category_code VARCHAR(40) NOT NULL,
    discount_type VARCHAR(30) NOT NULL,
    discount_amount DECIMAL(19,2) NOT NULL,
    discount_percent DECIMAL(5,2) NULL,
    reason VARCHAR(1000) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE NULL,
    approved_by CHAR(36) NOT NULL,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL,
    KEY idx_fee_discounts_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS fee_waivers (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    fee_category_code VARCHAR(40) NOT NULL,
    waiver_type VARCHAR(30) NOT NULL,
    waiver_amount DECIMAL(19,2) NOT NULL,
    waiver_percent DECIMAL(5,2) NULL,
    reason VARCHAR(1000) NOT NULL,
    approved_by CHAR(36) NOT NULL,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL,
    KEY idx_fee_waivers_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS financial_adjustments (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NULL,
    adjustment_type VARCHAR(30) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    reference_id CHAR(36) NULL,
    reference_type VARCHAR(40) NULL,
    KEY idx_fin_adj_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS payment_methods (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    channel_type VARCHAR(40) NOT NULL,
    configuration VARCHAR(2000) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    requires_verification BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT NULL DEFAULT 0,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_pay_methods_inst_code (institution_id, code)
);

CREATE TABLE IF NOT EXISTS sponsorships (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(180) NOT NULL,
    sponsor_name VARCHAR(180) NOT NULL,
    sponsor_type VARCHAR(40) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    committed_amount DECIMAL(19,2) NOT NULL,
    maximum_award_amount DECIMAL(19,2) NOT NULL,
    eligibility_criteria VARCHAR(2000) NULL,
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sponsorships_inst_code (institution_id, code)
);

CREATE TABLE IF NOT EXISTS sponsorship_allocations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    sponsorship_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    allocated_amount DECIMAL(19,2) NOT NULL,
    paid_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    notes VARCHAR(1000) NULL,
    KEY idx_sponsorship_alloc_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS student_accounts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    account_number VARCHAR(40) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    opening_balance DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    total_debits DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    total_credits DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    closing_balance DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    last_transaction_at TIMESTAMP NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_student_accounts_inst_student (institution_id, student_id)
);
