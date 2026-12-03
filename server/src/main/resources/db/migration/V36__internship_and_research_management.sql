CREATE TABLE internship_hosts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(160) NOT NULL,
    address VARCHAR(300) NOT NULL,
    contact_name VARCHAR(120) NOT NULL,
    contact_email VARCHAR(180) NOT NULL,
    contact_phone VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_internship_hosts PRIMARY KEY (id),
    CONSTRAINT uq_internship_hosts_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_internship_hosts_code UNIQUE (institution_id, code),
    CONSTRAINT fk_internship_hosts_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE internship_placements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    host_id CHAR(36) NOT NULL,
    position VARCHAR(160) NOT NULL,
    learning_objectives VARCHAR(2000) NOT NULL,
    faculty_supervisor_id CHAR(36),
    industry_supervisor_name VARCHAR(120),
    industry_supervisor_email VARCHAR(180),
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    decision_note VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by CHAR(36),
    reviewed_at TIMESTAMP,
    CONSTRAINT pk_internship_placements PRIMARY KEY (id),
    CONSTRAINT uq_internship_placements_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_internship_placements_reference UNIQUE (institution_id, reference),
    CONSTRAINT uq_internship_placements_student_period UNIQUE (institution_id, student_id, academic_period_id),
    CONSTRAINT fk_internship_placements_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_internship_placements_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_internship_placements_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_internship_placements_host FOREIGN KEY (institution_id, host_id)
        REFERENCES internship_hosts (institution_id, id),
    CONSTRAINT fk_internship_placements_supervisor FOREIGN KEY (institution_id, faculty_supervisor_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_internship_placements_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_internship_placements_dates CHECK (ends_on >= starts_on)
);

CREATE TABLE internship_logbook_entries (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    placement_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    work_date DATE NOT NULL,
    activity_summary VARCHAR(3000) NOT NULL,
    learning_outcomes VARCHAR(2000) NOT NULL,
    hours DECIMAL(5,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by CHAR(36),
    reviewed_at TIMESTAMP,
    review_note VARCHAR(1000),
    CONSTRAINT pk_internship_logbook_entries PRIMARY KEY (id),
    CONSTRAINT uq_internship_logbook_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_internship_logbook_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_internship_logbook_placement FOREIGN KEY (institution_id, placement_id)
        REFERENCES internship_placements (institution_id, id),
    CONSTRAINT fk_internship_logbook_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_internship_logbook_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_internship_logbook_hours CHECK (hours >= 0.25 AND hours <= 24.00)
);

CREATE TABLE research_projects (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    abstract_text VARCHAR(3000) NOT NULL,
    proposal_url VARCHAR(1000),
    supervisor_id CHAR(36),
    status VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    ethics_required BOOLEAN NOT NULL DEFAULT FALSE,
    ethics_reference VARCHAR(80),
    ethics_decision_note VARCHAR(1200),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at TIMESTAMP,
    reviewed_by CHAR(36),
    CONSTRAINT pk_research_projects PRIMARY KEY (id),
    CONSTRAINT uq_research_projects_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_research_projects_reference UNIQUE (institution_id, reference),
    CONSTRAINT fk_research_projects_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_research_projects_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_research_projects_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_research_projects_supervisor FOREIGN KEY (institution_id, supervisor_id)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_research_projects_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE research_milestones (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    project_id CHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(1000),
    due_on DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    completed_at TIMESTAMP,
    CONSTRAINT pk_research_milestones PRIMARY KEY (id),
    CONSTRAINT uq_research_milestones_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_research_milestones_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_research_milestones_project FOREIGN KEY (institution_id, project_id)
        REFERENCES research_projects (institution_id, id)
);

CREATE INDEX ix_internship_placements_queue
    ON internship_placements (institution_id, status, created_at);
CREATE INDEX ix_internship_placements_supervisor
    ON internship_placements (institution_id, faculty_supervisor_id, status);
CREATE INDEX ix_internship_logbook_queue
    ON internship_logbook_entries (institution_id, status, submitted_at);
CREATE INDEX ix_research_projects_queue
    ON research_projects (institution_id, status, created_at);
CREATE INDEX ix_research_projects_supervisor
    ON research_projects (institution_id, supervisor_id, status);
CREATE INDEX ix_research_milestones_due
    ON research_milestones (institution_id, project_id, due_on);
