ALTER TABLE job_applicants
    ADD COLUMN panel_score DECIMAL(5,2) NULL,
    ADD COLUMN panel_notes VARCHAR(2000) NULL,
    ADD COLUMN panel_members_json TEXT NULL,
    ADD COLUMN shortlisting_notes VARCHAR(2000) NULL;

ALTER TABLE certificates
    ADD COLUMN sha256_hash CHAR(64) NULL,
    ADD COLUMN storage_key VARCHAR(255) NULL,
    ADD COLUMN signed_payload TEXT NULL;

ALTER TABLE academic_transcripts
    ADD COLUMN sha256_hash CHAR(64) NULL,
    ADD COLUMN storage_key VARCHAR(255) NULL,
    ADD COLUMN signed_payload TEXT NULL;

CREATE TABLE IF NOT EXISTS library_fine_holds (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    fine_charge_id CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    released_at TIMESTAMP NULL,
    released_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_library_fine_hold_charge (institution_id, fine_charge_id)
);
