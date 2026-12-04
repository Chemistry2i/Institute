CREATE TABLE retention_policies (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    resource_type VARCHAR(40) NOT NULL DEFAULT 'AUDIT_EVENTS',
    retention_days INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    reason VARCHAR(500) NOT NULL,
    created_by CHAR(36) NOT NULL,
    updated_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_retention_policies PRIMARY KEY (id),
    CONSTRAINT uq_retention_policies_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_retention_policies_resource UNIQUE (institution_id, resource_type),
    CONSTRAINT fk_retention_policies_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_retention_policies_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_retention_policies_updater
        FOREIGN KEY (institution_id, updated_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_retention_policies_days CHECK (retention_days BETWEEN 1 AND 36500),
    CONSTRAINT ck_retention_policies_resource CHECK (resource_type = 'AUDIT_EVENTS')
);

CREATE TABLE retention_approval_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    policy_id CHAR(36) NOT NULL,
    retention_days_snapshot INTEGER NOT NULL,
    cutoff_at TIMESTAMP NOT NULL,
    candidate_count BIGINT NOT NULL,
    requested_by CHAR(36) NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    decision_reason VARCHAR(500) NULL,
    CONSTRAINT pk_retention_approval_requests PRIMARY KEY (id),
    CONSTRAINT uq_retention_approval_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_retention_approval_requests_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_retention_approval_requests_policy
        FOREIGN KEY (institution_id, policy_id) REFERENCES retention_policies (institution_id, id),
    CONSTRAINT fk_retention_approval_requests_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_retention_approval_requests_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_retention_approval_requests_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_retention_approval_requests_snapshot
        CHECK (retention_days_snapshot BETWEEN 1 AND 36500 AND candidate_count >= 0)
);

CREATE INDEX ix_retention_approval_requests_pending
    ON retention_approval_requests (institution_id, policy_id, status, requested_at);
