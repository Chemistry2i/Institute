CREATE TABLE maintenance_windows (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    title VARCHAR(120) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP NULL,
    cancelled_by CHAR(36) NULL,
    CONSTRAINT pk_maintenance_windows PRIMARY KEY (id),
    CONSTRAINT uq_maintenance_windows_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_maintenance_windows_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_maintenance_windows_creator
        FOREIGN KEY (institution_id, created_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_maintenance_windows_canceller
        FOREIGN KEY (institution_id, cancelled_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_maintenance_windows_interval CHECK (ends_at > starts_at)
);

CREATE INDEX ix_maintenance_windows_current
    ON maintenance_windows (institution_id, published, cancelled_at, starts_at, ends_at);
