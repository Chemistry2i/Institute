CREATE TABLE applicant_portal_accounts (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    email_verified_at TIMESTAMP NULL,
    phone_verified_at TIMESTAMP NULL,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_applicant_portal_accounts_institution_id (institution_id, id),
    UNIQUE KEY uq_applicant_portal_accounts_email (institution_id, email),
    CONSTRAINT fk_applicant_portal_account_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE applicant_account_challenges (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    purpose VARCHAR(30) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP NULL,
    failed_attempts INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY ix_applicant_challenge_account_purpose (institution_id, account_id, purpose, created_at),
    KEY ix_applicant_challenge_expiry (expires_at),
    CONSTRAINT fk_applicant_challenge_account
        FOREIGN KEY (institution_id, account_id)
        REFERENCES applicant_portal_accounts (institution_id, id)
);

CREATE TABLE applicant_portal_sessions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    issued_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_applicant_session_token_hash (token_hash),
    KEY ix_applicant_session_account (institution_id, account_id, revoked_at),
    KEY ix_applicant_session_expiry (expires_at),
    CONSTRAINT fk_applicant_session_account
        FOREIGN KEY (institution_id, account_id)
        REFERENCES applicant_portal_accounts (institution_id, id)
);

ALTER TABLE admission_applications
    ADD COLUMN applicant_account_id CHAR(36) NULL;

CREATE INDEX ix_admission_application_applicant_account
    ON admission_applications (institution_id, applicant_account_id, created_at);

ALTER TABLE admission_applications
    ADD CONSTRAINT fk_admission_application_applicant_account
    FOREIGN KEY (institution_id, applicant_account_id)
    REFERENCES applicant_portal_accounts (institution_id, id);
