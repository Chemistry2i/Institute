CREATE TABLE library_catalogue_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    title VARCHAR(240) NOT NULL,
    author VARCHAR(160) NOT NULL,
    isbn VARCHAR(20),
    publisher VARCHAR(160),
    subject VARCHAR(120),
    publication_year INT,
    CONSTRAINT pk_library_catalogue_items PRIMARY KEY (id),
    CONSTRAINT uq_library_catalogue_institution_id UNIQUE (institution_id, id),
    CONSTRAINT fk_library_catalogue_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE INDEX ix_library_catalogue_title ON library_catalogue_items (institution_id, title);

CREATE TABLE library_copies (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    catalogue_item_id CHAR(36) NOT NULL,
    barcode VARCHAR(50) NOT NULL,
    location VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT pk_library_copies PRIMARY KEY (id),
    CONSTRAINT uq_library_copies_institution_id UNIQUE (institution_id, id),
    CONSTRAINT uq_library_copies_barcode UNIQUE (institution_id, barcode),
    CONSTRAINT fk_library_copies_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_copies_catalogue FOREIGN KEY (institution_id, catalogue_item_id)
        REFERENCES library_catalogue_items (institution_id, id)
);

CREATE INDEX ix_library_copies_catalogue_status ON library_copies (institution_id, catalogue_item_id, status);

CREATE TABLE library_loans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    copy_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    issued_at TIMESTAMP NOT NULL,
    due_on DATE NOT NULL,
    returned_at TIMESTAMP NULL,
    renewal_count INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_library_loans PRIMARY KEY (id),
    CONSTRAINT uq_library_loans_institution_id UNIQUE (institution_id, id),
    CONSTRAINT fk_library_loans_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_loans_copy FOREIGN KEY (institution_id, copy_id)
        REFERENCES library_copies (institution_id, id),
    CONSTRAINT fk_library_loans_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE INDEX ix_library_loans_active ON library_loans (institution_id, returned_at, due_on);
CREATE INDEX ix_library_loans_student ON library_loans (institution_id, student_id, returned_at);

CREATE TABLE library_clearances (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    checked_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_library_clearances PRIMARY KEY (id),
    CONSTRAINT uq_library_clearances_institution_id UNIQUE (institution_id, id),
    CONSTRAINT fk_library_clearances_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_library_clearances_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE INDEX ix_library_clearances_history ON library_clearances (institution_id, checked_at);

CREATE TABLE document_templates (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    template_key VARCHAR(80) NOT NULL,
    version INT NOT NULL,
    name VARCHAR(120) NOT NULL,
    document_title VARCHAR(160) NOT NULL,
    institution_name VARCHAR(180) NOT NULL,
    institution_address VARCHAR(300),
    logo_url VARCHAR(500),
    header_text VARCHAR(300),
    body_text TEXT NOT NULL,
    signature_label VARCHAR(120) NOT NULL,
    footer_text VARCHAR(300),
    status VARCHAR(20) NOT NULL,
    CONSTRAINT pk_document_templates PRIMARY KEY (id),
    CONSTRAINT uq_document_templates_institution_id UNIQUE (institution_id, id),
    CONSTRAINT uq_document_templates_version UNIQUE (institution_id, template_key, version),
    CONSTRAINT fk_document_templates_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE issued_documents (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    template_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    student_number VARCHAR(30) NOT NULL,
    student_name VARCHAR(170) NOT NULL,
    issued_by CHAR(36),
    issued_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_issued_documents PRIMARY KEY (id),
    CONSTRAINT uq_issued_documents_reference UNIQUE (reference),
    CONSTRAINT uq_issued_documents_institution_id UNIQUE (institution_id, id),
    CONSTRAINT fk_issued_documents_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_issued_documents_template FOREIGN KEY (institution_id, template_id)
        REFERENCES document_templates (institution_id, id),
    CONSTRAINT fk_issued_documents_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_issued_documents_actor FOREIGN KEY (institution_id, issued_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_issued_documents_history ON issued_documents (institution_id, issued_at);
