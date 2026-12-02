CREATE TABLE official_document_requests (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    template_id CHAR(36) NOT NULL,
    request_note VARCHAR(1000) NULL,
    requested_by CHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL,
    decided_by CHAR(36) NULL,
    decided_at TIMESTAMP NULL,
    decision_note VARCHAR(1000) NULL,
    issued_document_id CHAR(36) NULL,
    CONSTRAINT pk_official_document_requests PRIMARY KEY (id),
    CONSTRAINT uq_official_document_requests_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_official_document_requests_issued UNIQUE (institution_id, issued_document_id),
    CONSTRAINT fk_official_document_requests_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_official_document_requests_template
        FOREIGN KEY (institution_id, template_id) REFERENCES document_templates (institution_id, id),
    CONSTRAINT fk_official_document_requests_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_official_document_requests_decider
        FOREIGN KEY (institution_id, decided_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_official_document_requests_issued
        FOREIGN KEY (institution_id, issued_document_id) REFERENCES issued_documents (institution_id, id)
);

CREATE INDEX ix_official_document_requests_student
    ON official_document_requests (institution_id, student_id, requested_at);
CREATE INDEX ix_official_document_requests_queue
    ON official_document_requests (institution_id, status, requested_at);
