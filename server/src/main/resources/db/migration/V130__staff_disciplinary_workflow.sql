-- V130: staff disciplinary workflow tables (mirrors the student disciplinary model)

CREATE TABLE IF NOT EXISTS staff_disciplinary_cases (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_reference VARCHAR(60) NOT NULL,
    staff_account_id CHAR(36) NOT NULL,
    staff_number VARCHAR(60) NULL,
    category VARCHAR(80) NOT NULL,
    allegation VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    reported_by CHAR(36) NULL,
    reported_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_staff_disciplinary_case_ref (institution_id, case_reference)
);

CREATE TABLE IF NOT EXISTS staff_disciplinary_evidence (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NULL,
    file_reference VARCHAR(500) NULL,
    submitted_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS staff_disciplinary_hearings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    hearing_date DATE NULL,
    panel_members VARCHAR(500) NULL,
    outcome_notes VARCHAR(2000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS staff_disciplinary_decisions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    case_id CHAR(36) NOT NULL,
    sanction VARCHAR(200) NOT NULL,
    decision_note VARCHAR(2000) NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    appeal_deadline DATE NULL,
    appeal_status VARCHAR(30) NOT NULL DEFAULT 'NONE',
    appeal_note VARCHAR(2000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
