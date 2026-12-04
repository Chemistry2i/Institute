CREATE TABLE background_job_executions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    job_type VARCHAR(100) NOT NULL,
    reference_id VARCHAR(36) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    next_retry_at TIMESTAMP NULL,
    last_error VARCHAR(4000) NULL,
    logs VARCHAR(4000) NULL,
    CONSTRAINT pk_background_job_executions PRIMARY KEY (id),
    CONSTRAINT uq_background_job_executions_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_background_job_executions_institution FOREIGN KEY (institution_id)
        REFERENCES institutions (id)
);

CREATE INDEX ix_background_job_executions_queue
    ON background_job_executions (institution_id, status, next_retry_at);
