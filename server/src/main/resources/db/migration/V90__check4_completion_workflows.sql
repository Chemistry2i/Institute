ALTER TABLE institutional_rules
    ADD COLUMN late_registration_fee_amount DECIMAL(14,2) NOT NULL DEFAULT 50000.00;

CREATE TABLE IF NOT EXISTS person_identity_links (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    person_id CHAR(36) NOT NULL,
    applicant_id CHAR(36) NULL,
    student_id CHAR(36) NULL,
    staff_account_id CHAR(36) NULL,
    alumni_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_person_identity_links_person (institution_id, person_id)
);

CREATE TABLE IF NOT EXISTS alumni_mentorship_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    alumni_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    request_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    message VARCHAR(2000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS alumni_donation_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    alumni_id CHAR(36) NOT NULL,
    purpose VARCHAR(200) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(30) NOT NULL,
    payment_reference VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS e_library_access_grants (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    person_id CHAR(36) NOT NULL,
    repository_item_id CHAR(36) NULL,
    grant_type VARCHAR(30) NOT NULL,
    expires_at TIMESTAMP NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
