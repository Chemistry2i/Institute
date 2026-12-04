CREATE TABLE configuration_baseline_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    snapshot_json TEXT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    decision_reason VARCHAR(500) NULL,
    approved_at TIMESTAMP NULL,
    CONSTRAINT pk_configuration_baseline_requests PRIMARY KEY (id),
    CONSTRAINT uq_configuration_baseline_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_configuration_baseline_requests_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_configuration_baseline_requests_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_configuration_baseline_requests_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_configuration_baseline_requests_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_configuration_baseline_requests_decision
        CHECK ((status = 'PENDING' AND decided_at IS NULL AND decided_by IS NULL)
            OR (status IN ('APPROVED', 'REJECTED') AND decided_at IS NOT NULL AND decided_by IS NOT NULL)),
    CONSTRAINT ck_configuration_baseline_requests_approval
        CHECK ((status = 'APPROVED' AND approved_at IS NOT NULL)
            OR (status <> 'APPROVED' AND approved_at IS NULL))
);

CREATE INDEX ix_configuration_baselines_approved
    ON configuration_baseline_requests (institution_id, status, approved_at);
