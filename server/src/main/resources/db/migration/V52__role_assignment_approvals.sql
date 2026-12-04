CREATE TABLE role_assignment_approval_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    requested_role_names VARCHAR(1000) NOT NULL,
    previous_role_names VARCHAR(1000) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decided_by CHAR(36) NULL,
    decision_note VARCHAR(500) NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP NULL,
    CONSTRAINT pk_role_assignment_approval_requests PRIMARY KEY (id),
    CONSTRAINT uq_role_assignment_approval_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_role_assignment_approval_requests_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_role_assignment_approval_requests_account
        FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_role_assignment_approval_requests_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_role_assignment_approval_requests_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_role_assignment_approval_requests_queue
    ON role_assignment_approval_requests (institution_id, status, requested_at);

DELETE FROM role_permissions
WHERE (role_name = 'PROCUREMENT_OFFICER' AND permission_code = 'procurement:approve')
   OR (role_name = 'COMMUNICATIONS_OFFICER' AND permission_code = 'communications:approve')
   OR (role_name = 'SCHOLARSHIP_OFFICER' AND permission_code = 'scholarships:approve');
