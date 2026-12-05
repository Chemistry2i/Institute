CREATE TABLE external_examiner_moderations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    grant_id CHAR(36) NOT NULL,
    script_code VARCHAR(80) NOT NULL,
    decision VARCHAR(24) NOT NULL,
    note VARCHAR(1000) NOT NULL,
    examiner_name VARCHAR(150) NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_external_moderation_script
        UNIQUE (institution_id, grant_id, script_code),
    CONSTRAINT fk_external_moderation_grant
        FOREIGN KEY (institution_id, grant_id)
        REFERENCES external_examiner_grants (institution_id, id)
);
