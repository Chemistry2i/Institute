CREATE TABLE notification_preferences (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    recipient_user_id CHAR(36) NOT NULL,
    email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_notification_preferences PRIMARY KEY (id),
    CONSTRAINT uq_notification_preferences_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_notification_preferences_recipient UNIQUE (institution_id, recipient_user_id),
    CONSTRAINT fk_notification_preferences_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_notification_preferences_recipient
        FOREIGN KEY (institution_id, recipient_user_id) REFERENCES user_accounts (institution_id, id)
);
