-- Check5 staff-training, examination-ops, invigilation, QA, research and governance gap entities.
-- CREATE TABLE IF NOT EXISTS matching JPA entities exactly for Hibernate schema validation.

CREATE TABLE IF NOT EXISTS staff_training_requests (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL, training_title VARCHAR(200) NOT NULL,
    provider VARCHAR(200) NULL, start_date DATE NULL, end_date DATE NULL,
    cost DECIMAL(18,2) NULL, currency VARCHAR(3) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING', approved_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS staff_training_records (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL, training_request_id CHAR(36) NULL,
    completed_at TIMESTAMP NULL, outcome VARCHAR(2000) NULL,
    certificate_reference VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS examination_paper_versions (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    examination_paper_id CHAR(36) NOT NULL, version_number INT NOT NULL,
    file_reference VARCHAR(500) NULL, storage_key VARCHAR(255) NULL,
    sha256_hash VARCHAR(64) NULL, status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    prepared_by CHAR(36) NULL, approved_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS examination_moderations (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    examination_paper_id CHAR(36) NOT NULL, moderator_id CHAR(36) NULL,
    moderation_type VARCHAR(20) NOT NULL, observations VARCHAR(3000) NULL,
    corrections VARCHAR(3000) NULL, status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    decided_by CHAR(36) NULL, decided_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS invigilation_assignments (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    examination_schedule_id CHAR(36) NULL, examination_session_id CHAR(36) NOT NULL,
    staff_account_id CHAR(36) NOT NULL, venue_id CHAR(36) NULL,
    role VARCHAR(30) NOT NULL, assigned_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS invigilation_reports (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    assignment_id CHAR(36) NOT NULL, incidents VARCHAR(3000) NULL,
    attendance_count INT NULL, report VARCHAR(4000) NULL,
    submitted_by CHAR(36) NULL, status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS quality_assurance_reviews (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NULL, programme_id CHAR(36) NULL,
    review_type VARCHAR(40) NOT NULL, scheduled_on DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED', findings_summary VARCHAR(4000) NULL,
    completed_on DATE NULL, created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS quality_assurance_findings (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    review_id CHAR(36) NOT NULL, finding VARCHAR(3000) NOT NULL,
    severity VARCHAR(20) NOT NULL, recommendation VARCHAR(3000) NULL,
    due_date DATE NULL, status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS research_proposals (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    reference VARCHAR(80) NOT NULL, title VARCHAR(300) NOT NULL,
    principal_investigator_id CHAR(36) NULL, department_id CHAR(36) NULL,
    objectives VARCHAR(4000) NULL, estimated_budget DECIMAL(18,2) NULL,
    currency VARCHAR(3) NULL, status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS research_team_members (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    proposal_id CHAR(36) NULL, project_id CHAR(36) NULL,
    member_id CHAR(36) NOT NULL, role VARCHAR(80) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS meeting_agendas (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL, title VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NULL, presenter_id CHAR(36) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS meeting_attendees (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL, user_id CHAR(36) NOT NULL,
    attended BOOLEAN NOT NULL DEFAULT FALSE, apologies VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS meeting_minutes (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL, minute_text VARCHAR(4000) NOT NULL,
    recorded_by CHAR(36) NULL, approved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS meeting_action_items (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL, resolution_id CHAR(36) NULL,
    title VARCHAR(300) NOT NULL, responsible_user_id CHAR(36) NULL,
    due_date DATE NULL, status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS policy_versions (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    policy_id CHAR(36) NOT NULL, version_number INT NOT NULL,
    change_summary VARCHAR(2000) NULL, document_reference VARCHAR(500) NULL,
    effective_from DATE NULL, approved_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS risk_mitigation_actions (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    risk_register_id CHAR(36) NOT NULL, action VARCHAR(1000) NOT NULL,
    responsible_user_id CHAR(36) NULL, due_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS compliance_reviews (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL, scope VARCHAR(1000) NULL,
    reviewed_by CHAR(36) NULL, review_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED', summary VARCHAR(4000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS audit_findings (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL, category VARCHAR(100) NULL,
    severity VARCHAR(20) NOT NULL, recommendation VARCHAR(2000) NULL,
    responsible_user_id CHAR(36) NULL, due_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN', linked_policy_id CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS integration_logs (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    integration_name VARCHAR(100) NOT NULL, direction VARCHAR(20) NULL,
    status VARCHAR(30) NOT NULL, message VARCHAR(2000) NULL,
    entity_type VARCHAR(80) NULL, entity_id VARCHAR(80) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS research_ethics_approvals (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    project_id CHAR(36) NULL, proposal_id CHAR(36) NULL,
    committee_decision VARCHAR(40) NOT NULL, conditions VARCHAR(2000) NULL,
    approved_by CHAR(36) NULL, expires_on DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS research_expenditures (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    funding_request_id CHAR(36) NULL, project_id CHAR(36) NULL,
    amount DECIMAL(18,2) NOT NULL, currency VARCHAR(3) NULL,
    description VARCHAR(1000) NULL, spent_on DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS research_progress_reports (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    project_id CHAR(36) NOT NULL, reported_by CHAR(36) NULL,
    progress_summary VARCHAR(4000) NOT NULL, percentage_complete INT NOT NULL DEFAULT 0,
    report_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));
