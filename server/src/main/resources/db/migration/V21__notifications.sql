CREATE TABLE notifications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    recipient_user_id CHAR(36) NULL,
    recipient VARCHAR(180) NOT NULL,
    subject VARCHAR(150) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUE',
    attempt_count INT NOT NULL DEFAULT 0,
    last_error VARCHAR(1000) NULL,
    next_attempt_at TIMESTAMP NULL,
    sent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT uq_notifications_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_notifications_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (institution_id, recipient_user_id) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_notifications_queue ON notifications (institution_id, status, next_attempt_at);
