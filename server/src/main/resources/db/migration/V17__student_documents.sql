CREATE TABLE student_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    document_name VARCHAR(100) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(80) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    uploaded_by CHAR(36) NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    review_note VARCHAR(1000) NULL,
    CONSTRAINT pk_student_documents PRIMARY KEY (id),
    CONSTRAINT uq_student_documents_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_student_documents_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_student_documents_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_student_documents_student FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_student_documents_uploader FOREIGN KEY (institution_id, uploaded_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_student_documents_reviewer FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_student_documents_queue ON student_documents (institution_id, status, uploaded_at);
CREATE INDEX ix_student_documents_student ON student_documents (institution_id, student_id, uploaded_at);
