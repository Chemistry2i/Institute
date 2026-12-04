-- V65: Academic partnerships, publications, research funding, advising cases, and project defence schedules

CREATE TABLE academic_partnerships (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    partner_name VARCHAR(180) NOT NULL,
    partnership_type VARCHAR(40) NOT NULL,
    scope_summary VARCHAR(1000) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_academic_partnerships PRIMARY KEY (id),
    CONSTRAINT fk_academic_partnerships_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE research_publications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    lead_account_id CHAR(36) NOT NULL,
    title VARCHAR(240) NOT NULL,
    publication_venue VARCHAR(180) NOT NULL,
    publication_year INT NOT NULL,
    doi_or_isbn VARCHAR(100),
    status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_research_publications PRIMARY KEY (id),
    CONSTRAINT fk_research_publications_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE research_funding_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    applicant_account_id CHAR(36) NOT NULL,
    project_title VARCHAR(180) NOT NULL,
    funder_name VARCHAR(160) NOT NULL,
    requested_amount DECIMAL(14,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_on DATE NOT NULL,
    CONSTRAINT pk_research_funding_requests PRIMARY KEY (id),
    CONSTRAINT fk_research_funding_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE academic_advising_cases (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    advisor_account_id CHAR(36),
    case_type VARCHAR(30) NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    recommendation VARCHAR(1000),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_academic_advising_cases PRIMARY KEY (id),
    CONSTRAINT fk_advising_cases_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE project_defence_schedules (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    research_project_id CHAR(36) NOT NULL,
    academic_unit_id CHAR(36) NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    venue VARCHAR(140) NOT NULL,
    panel_chair VARCHAR(140),
    outcome VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    CONSTRAINT pk_project_defence_schedules PRIMARY KEY (id),
    CONSTRAINT fk_project_defence_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
