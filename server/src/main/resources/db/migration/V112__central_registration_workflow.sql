ALTER TABLE admission_intakes
    ADD COLUMN academic_period_id CHAR(36) NULL;

ALTER TABLE admission_applications
    ADD COLUMN applicant_profile_confirmed_at TIMESTAMP NULL;

ALTER TABLE students
    ADD COLUMN middle_name VARCHAR(80) NULL,
    ADD COLUMN nationality VARCHAR(80) NULL,
    ADD COLUMN district VARCHAR(100) NULL,
    ADD COLUMN study_mode VARCHAR(30) NULL;

ALTER TABLE enrolment_verifications
    ADD COLUMN admission_application_id CHAR(36) NULL,
    ADD COLUMN academic_period_id CHAR(36) NULL,
    ADD COLUMN profile_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN offer_conditions_satisfied BOOLEAN NOT NULL DEFAULT TRUE;

CREATE UNIQUE INDEX uq_enrolment_verification_application
    ON enrolment_verifications (institution_id, admission_application_id);

CREATE INDEX ix_admission_intakes_academic_period
    ON admission_intakes (institution_id, academic_period_id);

ALTER TABLE admission_intakes
    ADD CONSTRAINT fk_admission_intakes_academic_period
    FOREIGN KEY (institution_id, academic_period_id)
    REFERENCES academic_periods (institution_id, id);

ALTER TABLE enrolment_verifications
    ADD CONSTRAINT fk_enrolment_verification_application
    FOREIGN KEY (institution_id, admission_application_id)
    REFERENCES admission_applications (institution_id, id);

ALTER TABLE enrolment_verifications
    ADD CONSTRAINT fk_enrolment_verification_academic_period
    FOREIGN KEY (institution_id, academic_period_id)
    REFERENCES academic_periods (institution_id, id);
