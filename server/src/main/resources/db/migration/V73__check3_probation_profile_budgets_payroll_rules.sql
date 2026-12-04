-- V73: CHECK3.md Remaining Workflows (Probation, Profile Changes, Budgets, Payroll, Appraisals, Movements, Policies, Institutional Rules)

CREATE TABLE IF NOT EXISTS institutional_rules (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    min_probation_gpa DECIMAL(4,2) NOT NULL DEFAULT 2.00,
    max_consecutive_probations INT NOT NULL DEFAULT 2,
    max_credits_per_semester INT NOT NULL DEFAULT 24,
    retake_fee_amount DECIMAL(14,2) NOT NULL DEFAULT 150000.00,
    retake_grade_policy VARCHAR(30) NOT NULL DEFAULT 'REPLACE',
    deferment_max_semesters INT NOT NULL DEFAULT 2,
    allow_self_profile_update BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_inst_rules_inst (institution_id)
);

CREATE TABLE IF NOT EXISTS academic_probation_records (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    gpa DECIMAL(4,2) NOT NULL,
    standing VARCHAR(40) NOT NULL,
    improvement_plan VARCHAR(1000) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_probation_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS student_profile_change_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    field_name VARCHAR(60) NOT NULL,
    current_value VARCHAR(255) NULL,
    requested_value VARCHAR(255) NOT NULL,
    reason VARCHAR(600) NOT NULL,
    supporting_reference VARCHAR(255) NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_prof_change_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS institutional_budgets (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    unit_or_department VARCHAR(160) NOT NULL,
    category VARCHAR(80) NOT NULL,
    allocated_amount DECIMAL(16,2) NOT NULL,
    committed_amount DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    spent_amount DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_budgets_inst (institution_id, academic_year)
);

CREATE TABLE IF NOT EXISTS payroll_runs (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    period_label VARCHAR(80) NOT NULL,
    pay_date DATE NOT NULL,
    total_gross DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    total_deductions DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    total_net DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_payroll_runs_inst (institution_id, pay_date)
);

CREATE TABLE IF NOT EXISTS payroll_items (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    payroll_run_id CHAR(36) NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    staff_number VARCHAR(60) NOT NULL,
    basic_salary DECIMAL(14,2) NOT NULL,
    allowances DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    deductions DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    net_pay DECIMAL(14,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'GENERATED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_payroll_items_run (institution_id, payroll_run_id)
);

CREATE TABLE IF NOT EXISTS staff_appraisals (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    staff_number VARCHAR(60) NOT NULL,
    review_period VARCHAR(60) NOT NULL,
    objectives_summary VARCHAR(1000) NOT NULL,
    score INT NOT NULL,
    rating VARCHAR(40) NOT NULL,
    reviewer_notes VARCHAR(500) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_staff_appraisals_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS staff_movement_requests (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    staff_name VARCHAR(160) NOT NULL,
    staff_number VARCHAR(60) NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    current_role_or_unit VARCHAR(160) NOT NULL,
    target_role_or_unit VARCHAR(160) NOT NULL,
    reason VARCHAR(600) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    decision_notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_staff_movements_inst (institution_id, status)
);

CREATE TABLE IF NOT EXISTS institutional_policies (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    policy_code VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    effective_date DATE NULL,
    summary VARCHAR(1200) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_policies_inst (institution_id, status)
);
