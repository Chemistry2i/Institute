CREATE TABLE student_sponsor_relationships (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    sponsor_account_id CHAR(36) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    relationship_type VARCHAR(20) NOT NULL,
    consent_status VARCHAR(20) NOT NULL,
    requested_at TIMESTAMP NOT NULL,
    consented_at TIMESTAMP NULL,
    declined_at TIMESTAMP NULL,
    revoked_at TIMESTAMP NULL,
    CONSTRAINT pk_student_sponsor_relationships PRIMARY KEY (id),
    CONSTRAINT uq_student_sponsor_relationships_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_student_sponsor_relationship UNIQUE (institution_id, student_id, sponsor_account_id),
    CONSTRAINT fk_student_sponsor_relationships_student
        FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    CONSTRAINT fk_student_sponsor_relationships_sponsor
        FOREIGN KEY (institution_id, sponsor_account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_student_sponsor_relationships_requester
        FOREIGN KEY (institution_id, requested_by) REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_student_sponsor_relationships_student
    ON student_sponsor_relationships (institution_id, student_id, consent_status);
CREATE INDEX ix_student_sponsor_relationships_sponsor
    ON student_sponsor_relationships (institution_id, sponsor_account_id, consent_status);
