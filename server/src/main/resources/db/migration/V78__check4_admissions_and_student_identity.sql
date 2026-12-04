ALTER TABLE admission_applications
    ADD COLUMN national_id VARCHAR(80) NULL,
    ADD COLUMN passport_number VARCHAR(80) NULL,
    ADD COLUMN person_id CHAR(36) NULL,
    ADD COLUMN application_fee_verified BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN duplicate_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN eligibility_score DECIMAL(8,2) NULL,
    ADD COLUMN eligibility_status VARCHAR(30) NOT NULL DEFAULT 'NOT_EVALUATED',
    ADD COLUMN offer_conditional BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN offer_conditions VARCHAR(1000) NULL,
    ADD COLUMN last_offer_reminder_on DATE NULL;

CREATE INDEX idx_admission_duplicate_national_id ON admission_applications (institution_id, national_id);
CREATE INDEX idx_admission_duplicate_passport ON admission_applications (institution_id, passport_number);

ALTER TABLE students ADD COLUMN person_id CHAR(36) NULL;
ALTER TABLE staff_profiles ADD COLUMN person_id CHAR(36) NULL;
ALTER TABLE admission_intakes ADD COLUMN application_fee_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00;

CREATE TABLE person_identities (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    first_name VARCHAR(80) NOT NULL,
    middle_name VARCHAR(80) NULL,
    last_name VARCHAR(80) NOT NULL,
    email VARCHAR(180) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_person_identity_tenant_id (institution_id, id),
    KEY idx_person_identity_email (institution_id, email)
);

CREATE TABLE admission_eligibility_criteria (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    intake VARCHAR(80) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    minimum_score DECIMAL(8,2) NOT NULL,
    borderline_score DECIMAL(8,2) NOT NULL,
    minimum_subjects INT NOT NULL DEFAULT 3,
    subject_weights JSON NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_admission_criteria (institution_id, intake, programme_id)
);

CREATE TABLE admission_fee_payments (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    payment_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'UGX',
    status VARCHAR(20) NOT NULL DEFAULT 'VERIFIED',
    verified_by CHAR(36) NULL,
    verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_admission_fee_payment_ref (institution_id, payment_reference),
    KEY idx_admission_fee_payment_app (institution_id, application_id)
);

CREATE TABLE student_digital_id_cards (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    card_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    lost_reported_at TIMESTAMP NULL,
    replacement_of CHAR(36) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_id_card_number (institution_id, card_number),
    UNIQUE KEY uk_student_id_card_code (institution_id, verification_code),
    KEY idx_student_id_card_current (institution_id, student_id, status)
);

CREATE TABLE student_credit_exemptions (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    credit_transfer_request_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    curriculum_id CHAR(36) NULL,
    course_unit_id CHAR(36) NOT NULL,
    credits_awarded INT NOT NULL,
    exemption_reference VARCHAR(60) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_credit_exemption_request (institution_id, credit_transfer_request_id),
    UNIQUE KEY uk_credit_exemption_course (institution_id, student_id, course_unit_id),
    KEY idx_credit_exemption_student (institution_id, student_id)
);

UPDATE students SET person_id = id WHERE person_id IS NULL;
UPDATE admission_applications SET person_id = COALESCE(student_id, id) WHERE person_id IS NULL;

INSERT IGNORE INTO person_identities (id, institution_id, first_name, middle_name, last_name, email)
SELECT person_id, institution_id, first_name, NULL, last_name, email
FROM students WHERE person_id IS NOT NULL
UNION ALL
SELECT person_id, institution_id, first_name, middle_name, last_name, email
FROM admission_applications WHERE person_id IS NOT NULL;

UPDATE staff_profiles profile
JOIN user_accounts account ON account.id = profile.account_id
    AND account.institution_id = profile.institution_id
LEFT JOIN person_identities person ON person.institution_id = profile.institution_id
    AND LOWER(person.email) = LOWER(account.email)
SET profile.person_id = COALESCE(person.id, profile.id)
WHERE profile.person_id IS NULL;

INSERT IGNORE INTO person_identities (id, institution_id, first_name, middle_name, last_name, email)
SELECT profile.person_id, profile.institution_id, account.first_name, NULL, account.last_name, account.email
FROM staff_profiles profile
JOIN user_accounts account ON account.id = profile.account_id
    AND account.institution_id = profile.institution_id
WHERE profile.person_id IS NOT NULL;

ALTER TABLE person_identities
    ADD CONSTRAINT fk_person_identities_institution
    FOREIGN KEY (institution_id) REFERENCES institutions (id);

ALTER TABLE admission_eligibility_criteria
    ADD CONSTRAINT fk_admission_criteria_institution
    FOREIGN KEY (institution_id) REFERENCES institutions (id),
    ADD CONSTRAINT fk_admission_criteria_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id);

ALTER TABLE admission_fee_payments
    ADD CONSTRAINT fk_admission_fee_payment_application_tenant
    FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id),
    ADD CONSTRAINT fk_admission_fee_payment_verifier_tenant
    FOREIGN KEY (institution_id, verified_by) REFERENCES user_accounts (institution_id, id);

ALTER TABLE students
    ADD CONSTRAINT fk_students_person_tenant
    FOREIGN KEY (institution_id, person_id) REFERENCES person_identities (institution_id, id);

ALTER TABLE staff_profiles
    ADD CONSTRAINT fk_staff_profiles_person_tenant
    FOREIGN KEY (institution_id, person_id) REFERENCES person_identities (institution_id, id);

ALTER TABLE admission_applications
    ADD CONSTRAINT fk_admission_applications_person_tenant
    FOREIGN KEY (institution_id, person_id) REFERENCES person_identities (institution_id, id);

ALTER TABLE student_digital_id_cards
    ADD CONSTRAINT fk_student_id_cards_student_tenant
    FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id);

ALTER TABLE credit_transfer_requests
    ADD CONSTRAINT uq_credit_transfer_institution_id UNIQUE (institution_id, id);

ALTER TABLE student_credit_exemptions
    ADD CONSTRAINT fk_credit_exemption_request_tenant
    FOREIGN KEY (institution_id, credit_transfer_request_id) REFERENCES credit_transfer_requests (institution_id, id),
    ADD CONSTRAINT fk_credit_exemption_student_tenant
    FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id),
    ADD CONSTRAINT fk_credit_exemption_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id),
    ADD CONSTRAINT fk_credit_exemption_course_tenant
    FOREIGN KEY (institution_id, course_unit_id) REFERENCES course_units (institution_id, id),
    ADD CONSTRAINT fk_credit_exemption_curriculum_tenant
    FOREIGN KEY (institution_id, curriculum_id) REFERENCES curriculum_versions (institution_id, id);
