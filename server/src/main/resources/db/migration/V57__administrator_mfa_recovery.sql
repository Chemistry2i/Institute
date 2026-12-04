CREATE TABLE mfa_recovery_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    target_account_id CHAR(36) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    decision_reason VARCHAR(500) NULL,
    CONSTRAINT pk_mfa_recovery_requests PRIMARY KEY (id),
    CONSTRAINT uq_mfa_recovery_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_mfa_recovery_requests_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_mfa_recovery_requests_target
        FOREIGN KEY (institution_id, target_account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_mfa_recovery_requests_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_mfa_recovery_requests_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_mfa_recovery_requests_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_mfa_recovery_requests_separation CHECK (requested_by <> target_account_id)
);

CREATE INDEX ix_mfa_recovery_requests_pending
    ON mfa_recovery_requests (institution_id, target_account_id, status, requested_at);
