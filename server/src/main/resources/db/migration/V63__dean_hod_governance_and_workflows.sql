-- V63: Dean/HOD academic governance, reporting hierarchy, delegations,
-- configurable approval engine, course coverage, meetings, planning,
-- accreditation, staff development, resource requests, and risk register.

ALTER TABLE course_results
    MODIFY COLUMN status VARCHAR(32) NOT NULL DEFAULT 'DRAFT';

CREATE TABLE reporting_relationships (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    subordinate_account_id CHAR(36) NOT NULL,
    supervisor_account_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36),
    relationship_type VARCHAR(40) NOT NULL DEFAULT 'ACADEMIC_LINE',
    starts_on DATE NOT NULL,
    ends_on DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reporting_relationships PRIMARY KEY (id),
    CONSTRAINT fk_reporting_rel_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_reporting_rel_institution ON reporting_relationships (institution_id, active);

CREATE TABLE authority_delegations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    delegator_account_id CHAR(36) NOT NULL,
    delegate_account_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36),
    scope_type VARCHAR(30) NOT NULL DEFAULT 'DEPARTMENT',
    permissions_csv VARCHAR(1000) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_authority_delegations PRIMARY KEY (id),
    CONSTRAINT fk_authority_delegations_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_authority_delegations_inst ON authority_delegations (institution_id, delegate_account_id, active);

CREATE TABLE approval_workflows (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(140) NOT NULL,
    module_key VARCHAR(40) NOT NULL,
    scope_level VARCHAR(30) NOT NULL DEFAULT 'DEPARTMENT',
    sequential BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_approval_workflows PRIMARY KEY (id),
    CONSTRAINT uq_approval_workflows_code UNIQUE (institution_id, code),
    CONSTRAINT fk_approval_workflows_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE approval_workflow_steps (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    workflow_id CHAR(36) NOT NULL,
    step_order INT NOT NULL,
    step_name VARCHAR(120) NOT NULL,
    approver_role VARCHAR(60) NOT NULL,
    required_permission VARCHAR(100),
    allow_return BOOLEAN NOT NULL DEFAULT TRUE,
    allow_delegate BOOLEAN NOT NULL DEFAULT TRUE,
    sla_hours INT,
    CONSTRAINT pk_approval_workflow_steps PRIMARY KEY (id),
    CONSTRAINT fk_approval_steps_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_approval_steps_workflow FOREIGN KEY (workflow_id) REFERENCES approval_workflows (id)
);
CREATE INDEX idx_approval_steps_wf ON approval_workflow_steps (workflow_id, step_order);

CREATE TABLE approval_instances (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    workflow_id CHAR(36) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(80) NOT NULL,
    academic_unit_id CHAR(36),
    title VARCHAR(180) NOT NULL,
    summary VARCHAR(1000),
    requested_by CHAR(36) NOT NULL,
    current_step_order INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_approval_instances PRIMARY KEY (id),
    CONSTRAINT fk_approval_instances_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_approval_instances_wf FOREIGN KEY (workflow_id) REFERENCES approval_workflows (id)
);
CREATE INDEX idx_approval_instances_inst ON approval_instances (institution_id, status);

CREATE TABLE approval_actions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    instance_id CHAR(36) NOT NULL,
    step_order INT NOT NULL,
    actor_user_id CHAR(36) NOT NULL,
    decision VARCHAR(30) NOT NULL,
    comment VARCHAR(500) NOT NULL,
    acted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_approval_actions PRIMARY KEY (id),
    CONSTRAINT fk_approval_actions_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_approval_actions_instance FOREIGN KEY (instance_id) REFERENCES approval_instances (id)
);
CREATE INDEX idx_approval_actions_instance ON approval_actions (instance_id, acted_at);

CREATE TABLE course_coverage_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36),
    lecturer_account_id CHAR(36),
    topic_title VARCHAR(180) NOT NULL,
    planned_date DATE NOT NULL,
    actual_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    delay_reason VARCHAR(500),
    notes VARCHAR(500),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_course_coverage_records PRIMARY KEY (id),
    CONSTRAINT fk_course_coverage_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_course_coverage_inst ON course_coverage_records (institution_id, offering_id);

CREATE TABLE governance_meetings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    scope_level VARCHAR(20) NOT NULL DEFAULT 'DEPARTMENT',
    title VARCHAR(180) NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    location VARCHAR(140),
    agenda VARCHAR(2000),
    minutes VARCHAR(4000),
    attendance_summary VARCHAR(1000),
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_governance_meetings PRIMARY KEY (id),
    CONSTRAINT fk_gov_meetings_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX idx_gov_meetings_inst ON governance_meetings (institution_id, academic_unit_id);

CREATE TABLE governance_resolutions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    meeting_id CHAR(36) NOT NULL,
    resolution_number VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    assigned_to_account_id CHAR(36),
    due_on DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    completed_at TIMESTAMP NULL,
    CONSTRAINT pk_governance_resolutions PRIMARY KEY (id),
    CONSTRAINT fk_gov_resolutions_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_gov_resolutions_meeting FOREIGN KEY (meeting_id) REFERENCES governance_meetings (id)
);

CREATE TABLE academic_work_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36),
    plan_type VARCHAR(30) NOT NULL DEFAULT 'DEPARTMENT_PLAN',
    title VARCHAR(180) NOT NULL,
    objectives VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_academic_work_plans PRIMARY KEY (id),
    CONSTRAINT fk_work_plans_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE programme_accreditations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36),
    accrediting_body VARCHAR(140) NOT NULL,
    reference_number VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'ACCREDITED',
    accredited_on DATE,
    expires_on DATE,
    next_review_on DATE,
    notes VARCHAR(1000),
    CONSTRAINT pk_programme_accreditations PRIMARY KEY (id),
    CONSTRAINT fk_prog_accred_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE staff_development_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36),
    record_type VARCHAR(30) NOT NULL,
    title VARCHAR(180) NOT NULL,
    provider_or_institution VARCHAR(160),
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    starts_on DATE,
    completed_on DATE,
    notes VARCHAR(1000),
    CONSTRAINT pk_staff_development_records PRIMARY KEY (id),
    CONSTRAINT fk_staff_dev_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE unit_resource_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    title VARCHAR(180) NOT NULL,
    justification VARCHAR(1000) NOT NULL,
    estimated_amount DECIMAL(14,2),
    currency CHAR(3),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    requested_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_unit_resource_requests PRIMARY KEY (id),
    CONSTRAINT fk_unit_res_req_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE academic_risk_registers (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    category VARCHAR(30) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    mitigation_plan VARCHAR(1000) NOT NULL,
    owner_account_id CHAR(36),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    identified_on DATE NOT NULL,
    CONSTRAINT pk_academic_risk_registers PRIMARY KEY (id),
    CONSTRAINT fk_academic_risk_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
