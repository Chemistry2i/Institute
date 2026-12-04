CREATE TABLE user_sessions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    issued_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    revoked_by CHAR(36) NULL,
    revoke_reason VARCHAR(500) NULL,
    CONSTRAINT pk_user_sessions PRIMARY KEY (id),
    CONSTRAINT uq_user_sessions_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_user_sessions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_user_sessions_account
        FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_user_sessions_revoker
        FOREIGN KEY (institution_id, revoked_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_user_sessions_account_expiry
    ON user_sessions (institution_id, account_id, expires_at);
