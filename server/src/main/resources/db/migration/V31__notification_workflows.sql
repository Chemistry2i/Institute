ALTER TABLE notifications
    MODIFY recipient VARCHAR(180) NULL,
    ADD COLUMN recipient_phone VARCHAR(40) NULL,
    ADD COLUMN category VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    ADD COLUMN read_at TIMESTAMP NULL,
    ADD COLUMN scheduled_at TIMESTAMP NULL,
    ADD COLUMN template_id CHAR(36) NULL,
    ADD COLUMN schedule_id CHAR(36) NULL,
    ADD COLUMN created_by CHAR(36) NULL;

ALTER TABLE notification_preferences
    ADD COLUMN sms_enabled BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE notification_templates (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    template_key VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(30) NOT NULL,
    subject_template VARCHAR(150) NOT NULL,
    body_template VARCHAR(4000) NOT NULL,
    allowed_variables VARCHAR(2000) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_notification_templates PRIMARY KEY (id),
    CONSTRAINT uq_notification_templates_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_notification_templates_key UNIQUE (institution_id, template_key),
    CONSTRAINT fk_notification_templates_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE notification_category_preferences (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    recipient_user_id CHAR(36) NOT NULL,
    category VARCHAR(30) NOT NULL,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sms_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_notification_category_preferences PRIMARY KEY (id),
    CONSTRAINT uq_notification_category_preferences_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_notification_category_preference UNIQUE (institution_id, recipient_user_id, category),
    CONSTRAINT fk_notification_category_preferences_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_notification_category_preferences_recipient
        FOREIGN KEY (institution_id, recipient_user_id) REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE notification_schedules (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    template_id CHAR(36) NOT NULL,
    recipient_user_id CHAR(36) NULL,
    recipient_email VARCHAR(180) NULL,
    recipient_phone VARCHAR(40) NULL,
    email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    sms_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    variables_json VARCHAR(4000) NOT NULL,
    next_run_at TIMESTAMP NOT NULL,
    frequency VARCHAR(20) NOT NULL,
    ends_at TIMESTAMP NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_run_at TIMESTAMP NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_notification_schedules PRIMARY KEY (id),
    CONSTRAINT uq_notification_schedules_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_notification_schedules_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_notification_schedules_template
        FOREIGN KEY (institution_id, template_id) REFERENCES notification_templates (institution_id, id),
    CONSTRAINT fk_notification_schedules_recipient
        FOREIGN KEY (institution_id, recipient_user_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_notification_schedules_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_notification_schedules_due ON notification_schedules (active, next_run_at);

CREATE TABLE notification_deliveries (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    notification_id CHAR(36) NOT NULL,
    channel VARCHAR(10) NOT NULL,
    recipient_address VARCHAR(180) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUE',
    attempt_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(1000) NULL,
    next_attempt_at TIMESTAMP NULL,
    sent_at TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    provider_message_id VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_notification_deliveries PRIMARY KEY (id),
    CONSTRAINT uq_notification_deliveries_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_notification_delivery_channel UNIQUE (institution_id, notification_id, channel),
    CONSTRAINT fk_notification_deliveries_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_notification_deliveries_notification
        FOREIGN KEY (institution_id, notification_id) REFERENCES notifications (institution_id, id)
);
CREATE INDEX ix_notification_delivery_due
    ON notification_deliveries (status, next_attempt_at);
CREATE INDEX ix_notification_delivery_provider
    ON notification_deliveries (institution_id, provider_message_id);

ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_template
        FOREIGN KEY (institution_id, template_id) REFERENCES notification_templates (institution_id, id),
    ADD CONSTRAINT fk_notifications_schedule
        FOREIGN KEY (institution_id, schedule_id) REFERENCES notification_schedules (institution_id, id),
    ADD CONSTRAINT fk_notifications_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id);

CREATE INDEX ix_notifications_inbox
    ON notifications (institution_id, recipient_user_id, created_at);
