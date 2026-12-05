CREATE TABLE external_examiner_grants (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    examiner_name VARCHAR(150) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_external_examiner_grants PRIMARY KEY (id),
    CONSTRAINT uq_external_examiner_token_hash UNIQUE (token_hash),
    CONSTRAINT uq_external_examiner_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_external_examiner_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_external_examiner_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id)
);

CREATE INDEX ix_external_examiner_grant_expiry
    ON external_examiner_grants (institution_id, expires_at, revoked_at);

CREATE TABLE award_classification_rules (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    classification VARCHAR(80) NOT NULL,
    minimum_cgpa DECIMAL(10,3) NOT NULL,
    maximum_cgpa DECIMAL(10,3) NULL,
    CONSTRAINT pk_award_classification_rules PRIMARY KEY (id),
    CONSTRAINT uq_award_classification_rule
        UNIQUE (institution_id, programme_id, classification),
    CONSTRAINT uq_award_classification_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_award_classification_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_award_classification_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id),
    CONSTRAINT ck_award_classification_range CHECK (maximum_cgpa IS NULL OR maximum_cgpa > minimum_cgpa)
);

CREATE INDEX ix_award_classification_programme
    ON award_classification_rules (institution_id, programme_id, minimum_cgpa);
