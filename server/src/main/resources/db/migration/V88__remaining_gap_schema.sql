ALTER TABLE fee_schedules
    ADD COLUMN academic_year_id CHAR(36) NULL,
    ADD COLUMN semester_id CHAR(36) NULL,
    ADD COLUMN faculty_id CHAR(36) NULL,
    ADD COLUMN department_id CHAR(36) NULL,
    ADD COLUMN programme_version_id CHAR(36) NULL,
    ADD COLUMN year_of_study INT NULL,
    ADD COLUMN study_mode VARCHAR(40) NULL,
    ADD COLUMN student_category VARCHAR(40) NULL,
    ADD COLUMN campus_id CHAR(36) NULL,
    ADD COLUMN admission_category VARCHAR(40) NULL;

CREATE TABLE exchange_rates (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    from_currency VARCHAR(3) NOT NULL,
    to_currency VARCHAR(3) NOT NULL,
    rate DECIMAL(18,8) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_exchange_rates_institution_pair_date (institution_id, from_currency, to_currency, effective_from)
);

CREATE TABLE course_exemptions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    previous_institution VARCHAR(200) NOT NULL,
    previous_programme VARCHAR(200) NOT NULL,
    previous_course_unit VARCHAR(200) NOT NULL,
    previous_grade VARCHAR(20) NULL,
    proposed_course_unit_id CHAR(36) NOT NULL,
    credits DECIMAL(5,2) NOT NULL,
    exemption_reference VARCHAR(80) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE results_remark_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    course_result_id CHAR(36) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    decision_notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE academic_improvement_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    target_gpa DECIMAL(5,2) NULL,
    action_plan VARCHAR(2000) NOT NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE discontinuation_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    effective_on DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE student_return_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    intended_period_id CHAR(36) NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE disciplinary_evidence (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    document_url VARCHAR(1000) NULL,
    submitted_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE disciplinary_hearings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    hearing_at TIMESTAMP NOT NULL,
    chairperson_id CHAR(36) NULL,
    notes VARCHAR(2000) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE disciplinary_decisions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    disciplinary_case_id CHAR(36) NOT NULL,
    decision VARCHAR(1000) NOT NULL,
    sanction VARCHAR(1000) NULL,
    effective_on DATE NULL,
    decided_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE complaint_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    complaint_id CHAR(36) NOT NULL,
    assignee_id CHAR(36) NOT NULL,
    assigned_by CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE complaint_resolutions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    complaint_id CHAR(36) NOT NULL,
    resolution_summary VARCHAR(2000) NOT NULL,
    resolved_by CHAR(36) NULL,
    resolved_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE payment_reconciliation_batches (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_reference VARCHAR(80) NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    started_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_payment_reconciliation_batch_reference (institution_id, batch_reference)
);

CREATE TABLE payment_reconciliation_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    external_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    matched_payment_id CHAR(36) NULL,
    mismatch_reason VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE financial_adjustment_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    adjustment_type VARCHAR(30) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    decided_by CHAR(36) NULL,
    decision_notes VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE refund_transactions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    refund_request_id CHAR(36) NOT NULL,
    transaction_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    processed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE budget_allocations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    budget_id CHAR(36) NOT NULL,
    cost_centre VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    fiscal_period VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE budget_revisions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    budget_id CHAR(36) NOT NULL,
    previous_amount DECIMAL(18,2) NOT NULL,
    revised_amount DECIMAL(18,2) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE purchase_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    request_reference VARCHAR(80) NOT NULL,
    requester_id CHAR(36) NOT NULL,
    department_id CHAR(36) NULL,
    description VARCHAR(2000) NOT NULL,
    estimated_amount DECIMAL(18,2) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE procurement_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    plan_name VARCHAR(150) NOT NULL,
    fiscal_year VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE supplier_quotations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    supplier_id CHAR(36) NOT NULL,
    purchase_request_id CHAR(36) NULL,
    quotation_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    valid_until DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE supplier_payments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    supplier_id CHAR(36) NOT NULL,
    supplier_invoice_id CHAR(36) NULL,
    payment_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE payroll_periods (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    period_name VARCHAR(30) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE payroll_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payroll_period_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    gross_pay DECIMAL(18,2) NOT NULL,
    deductions DECIMAL(18,2) NOT NULL,
    net_pay DECIMAL(18,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE payroll_approvals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payroll_period_id CHAR(36) NOT NULL,
    approver_id CHAR(36) NOT NULL,
    decision VARCHAR(30) NOT NULL,
    decision_notes VARCHAR(1000) NULL,
    decided_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE payslips (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payroll_record_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    storage_key VARCHAR(255) NULL,
    sha256_hash VARCHAR(64) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_payslip_document (institution_id, document_number)
);

CREATE TABLE staff_promotion_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    proposed_position VARCHAR(150) NOT NULL,
    effective_on DATE NULL,
    justification VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE staff_transfer_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    from_department_id CHAR(36) NULL,
    to_department_id CHAR(36) NOT NULL,
    effective_on DATE NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE staff_training_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    training_title VARCHAR(200) NOT NULL,
    provider VARCHAR(200) NULL,
    start_on DATE NULL,
    end_on DATE NULL,
    cost DECIMAL(18,2) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE staff_training_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    training_request_id CHAR(36) NULL,
    training_title VARCHAR(200) NOT NULL,
    completed_on DATE NULL,
    certificate_reference VARCHAR(100) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE examination_paper_versions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    examination_paper_id CHAR(36) NOT NULL,
    version_number INT NOT NULL,
    storage_key VARCHAR(255) NULL,
    sha256_hash VARCHAR(64) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_exam_paper_version (institution_id, examination_paper_id, version_number)
);

CREATE TABLE examination_moderations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    examination_paper_id CHAR(36) NOT NULL,
    moderator_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    comments VARCHAR(2000) NULL,
    moderated_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE examination_venues (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    venue_name VARCHAR(150) NOT NULL,
    campus_id CHAR(36) NULL,
    capacity INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE invigilation_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    examination_timetable_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NOT NULL,
    role VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE invigilation_reports (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    examination_timetable_id CHAR(36) NOT NULL,
    invigilator_id CHAR(36) NOT NULL,
    incident_summary VARCHAR(2000) NULL,
    attendance_count INT NULL,
    status VARCHAR(30) NOT NULL,
    submitted_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE quality_assurance_reviews (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    review_reference VARCHAR(80) NOT NULL,
    scope VARCHAR(200) NOT NULL,
    reviewer_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    completed_on DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE quality_assurance_findings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    review_id CHAR(36) NOT NULL,
    finding VARCHAR(2000) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE corrective_action_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    finding_id CHAR(36) NOT NULL,
    action VARCHAR(2000) NOT NULL,
    responsible_officer_id CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    closure_evidence VARCHAR(2000) NULL,
    closed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE accreditation_reviews (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    accreditation_body VARCHAR(200) NOT NULL,
    review_date DATE NOT NULL,
    outcome VARCHAR(40) NULL,
    report_reference VARCHAR(100) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_proposals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    proposal_reference VARCHAR(80) NOT NULL,
    title VARCHAR(300) NOT NULL,
    principal_investigator_id CHAR(36) NULL,
    budget DECIMAL(18,2) NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_team_members (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    staff_id CHAR(36) NULL,
    role VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_supervisors (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    supervisor_id CHAR(36) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_ethics_approvals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    committee_reference VARCHAR(100) NOT NULL,
    approval_status VARCHAR(30) NOT NULL,
    valid_from DATE NULL,
    valid_until DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_expenditure (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    category VARCHAR(100) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    expenditure_date DATE NOT NULL,
    reference VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE research_progress_reports (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    reporting_period VARCHAR(80) NOT NULL,
    narrative VARCHAR(4000) NOT NULL,
    milestones_completed INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE application_acknowledgements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    applicant_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE admission_letters (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    conditional_offer BOOLEAN NOT NULL DEFAULT FALSE,
    expires_on DATE NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_admission_letter_document (institution_id, document_number)
);

CREATE TABLE supplementary_examinations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    attempt_number INT NOT NULL,
    fee_assessment_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    scheduled_date DATE NULL,
    venue VARCHAR(160) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE fee_assessment_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    assessment_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE student_invoice_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    invoice_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE payment_receipt_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    payment_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE financial_statement_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    statement_period VARCHAR(80) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE examination_permit_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    permit_id CHAR(36) NOT NULL,
    document_number VARCHAR(80) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sha256_hash VARCHAR(64) NULL,
    PRIMARY KEY (id)
);

CREATE TABLE asset_assignments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    custodian_id CHAR(36) NULL,
    department_id CHAR(36) NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    returned_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_agendas (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    sequence_number INT NOT NULL,
    agenda_item VARCHAR(1000) NOT NULL,
    presenter_id CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_attendees (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    person_id CHAR(36) NOT NULL,
    attendance_status VARCHAR(30) NOT NULL,
    recorded_at TIMESTAMP NULL,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_minutes (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    minutes_text VARCHAR(4000) NOT NULL,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_resolutions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    resolution_text VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE meeting_action_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    action_text VARCHAR(2000) NOT NULL,
    responsible_officer_id CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    completed_at TIMESTAMP NULL,
    PRIMARY KEY (id)
);

CREATE TABLE policy_versions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    policy_id CHAR(36) NOT NULL,
    version_number INT NOT NULL,
    policy_text TEXT NOT NULL,
    effective_from DATE NULL,
    effective_to DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_policy_versions (institution_id, policy_id, version_number)
);

CREATE TABLE risk_mitigation_actions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    risk_register_id CHAR(36) NOT NULL,
    action_text VARCHAR(2000) NOT NULL,
    responsible_officer_id CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE compliance_reviews (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    review_reference VARCHAR(80) NOT NULL,
    compliance_area VARCHAR(150) NOT NULL,
    reviewer_id CHAR(36) NULL,
    outcome VARCHAR(40) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE audit_findings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    audit_reference VARCHAR(80) NOT NULL,
    finding VARCHAR(2000) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    responsible_officer_id CHAR(36) NULL,
    due_on DATE NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE integration_logs (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    integration_name VARCHAR(100) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    external_reference VARCHAR(200) NULL,
    status VARCHAR(30) NOT NULL,
    response_code VARCHAR(30) NULL,
    payload_summary VARCHAR(2000) NULL,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
