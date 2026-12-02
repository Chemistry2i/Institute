CREATE TABLE library_reservations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    catalogue_item_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    copy_id CHAR(36) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    ready_at TIMESTAMP NULL,
    fulfilled_at TIMESTAMP NULL,
    cancelled_at TIMESTAMP NULL,
    CONSTRAINT pk_library_reservations PRIMARY KEY (id),
    CONSTRAINT uq_library_reservations_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_library_reservations_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_reservations_catalogue FOREIGN KEY (institution_id, catalogue_item_id)
        REFERENCES library_catalogue_items (institution_id, id),
    CONSTRAINT fk_library_reservations_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_library_reservations_copy FOREIGN KEY (institution_id, copy_id)
        REFERENCES library_copies (institution_id, id)
);
CREATE INDEX ix_library_reservations_queue ON library_reservations (institution_id, status, requested_at);
CREATE INDEX ix_library_reservations_title ON library_reservations (institution_id, catalogue_item_id, status);

ALTER TABLE issued_documents
    ADD COLUMN storage_key VARCHAR(80) NULL,
    ADD COLUMN sha256_hash CHAR(64) NULL,
    ADD COLUMN file_size BIGINT NULL;
