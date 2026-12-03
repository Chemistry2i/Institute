CREATE TABLE communication_campaigns (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(32) NOT NULL,
    name VARCHAR(140) NOT NULL,
    template_id CHAR(36) NOT NULL,
    category VARCHAR(30) NOT NULL,
    subject_template VARCHAR(150) NOT NULL,
    body_template VARCHAR(4000) NOT NULL,
    allowed_variables_json VARCHAR(2000) NOT NULL,
    variables_json VARCHAR(4000) NOT NULL,
    audience_type VARCHAR(20) NOT NULL,
    audience_role VARCHAR(50),
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    created_by CHAR(36) NOT NULL,
    submitted_by CHAR(36),
    decided_by CHAR(36),
    decision_note VARCHAR(1200) NOT NULL DEFAULT '',
    scheduled_at TIMESTAMP NULL,
    dispatched_at TIMESTAMP NULL,
    recipient_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_communication_campaigns PRIMARY KEY (id),
    CONSTRAINT uq_communication_campaigns_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_communication_campaigns_reference UNIQUE (institution_id, reference),
    CONSTRAINT fk_communication_campaigns_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_communication_campaigns_template
        FOREIGN KEY (institution_id, template_id) REFERENCES notification_templates (institution_id, id),
    CONSTRAINT fk_communication_campaigns_audience_role
        FOREIGN KEY (audience_role) REFERENCES roles (name),
    CONSTRAINT fk_communication_campaigns_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_communication_campaigns_submitter
        FOREIGN KEY (institution_id, submitted_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_communication_campaigns_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_communication_campaign_audience CHECK (
        (audience_type = 'ALL_ACTIVE' AND audience_role IS NULL)
        OR (audience_type = 'ROLE' AND audience_role IS NOT NULL)
    ),
    CONSTRAINT ck_communication_campaign_recipient_count CHECK (recipient_count >= 0)
);
CREATE INDEX ix_communication_campaigns_status
    ON communication_campaigns (status, scheduled_at);

ALTER TABLE notifications
    ADD COLUMN campaign_id CHAR(36) NULL,
    ADD CONSTRAINT fk_notifications_campaign
        FOREIGN KEY (institution_id, campaign_id)
        REFERENCES communication_campaigns (institution_id, id);
CREATE INDEX ix_notifications_campaign
    ON notifications (institution_id, campaign_id, created_at);
