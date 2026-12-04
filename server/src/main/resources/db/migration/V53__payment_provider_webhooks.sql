CREATE TABLE payment_provider_events (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    provider VARCHAR(60) NOT NULL,
    provider_event_id VARCHAR(100) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL,
    payment_reference VARCHAR(60) NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL,
    error_message VARCHAR(1000) NULL,
    CONSTRAINT pk_payment_provider_events PRIMARY KEY (id),
    CONSTRAINT uq_payment_provider_events_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_payment_provider_events_provider_event UNIQUE (institution_id, provider, provider_event_id),
    CONSTRAINT fk_payment_provider_events_institution FOREIGN KEY (institution_id)
        REFERENCES institutions (id)
);

CREATE INDEX ix_payment_provider_events_received
    ON payment_provider_events (institution_id, received_at);
