-- V75: Create tables for remaining document and lifecycle domain entities so Hibernate ddl-auto=validate succeeds

CREATE TABLE IF NOT EXISTS alumni_confirmations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    alumni_profile_id CHAR(36) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    graduation_date DATE NOT NULL,
    programme_name VARCHAR(200) NOT NULL,
    award_classification VARCHAR(60) NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_alumni_conf_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS certificates (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    graduation_ceremony_id CHAR(36) NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    certificate_type VARCHAR(60) NOT NULL,
    award_classification VARCHAR(60) NULL,
    award_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_certificates_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS document_issuance_records (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    document_id CHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    issued_by CHAR(36) NOT NULL,
    issuing_office VARCHAR(100) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notes VARCHAR(500) NULL,
    KEY idx_doc_issuance_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS document_reissuance_records (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    original_document_id CHAR(36) NOT NULL,
    original_document_type VARCHAR(60) NOT NULL,
    original_document_number VARCHAR(60) NOT NULL,
    reissued_document_id CHAR(36) NOT NULL,
    reissued_document_type VARCHAR(60) NOT NULL,
    reissued_document_number VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    reissued_by CHAR(36) NOT NULL,
    reissued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reissuance_reason VARCHAR(1000) NOT NULL,
    KEY idx_doc_reissuance_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS document_revocations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    document_id CHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    revoked_by CHAR(36) NOT NULL,
    revoked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revocation_reason VARCHAR(1000) NOT NULL,
    replacement_document_id CHAR(36) NULL,
    KEY idx_doc_revocations_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS document_verification_codes (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    document_id CHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    student_id CHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_doc_verif_code (institution_id, verification_code)
);

CREATE TABLE IF NOT EXISTS document_versions (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    document_id CHAR(36) NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    version_number INT NOT NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL,
    storage_key VARCHAR(80) NULL,
    storage_url VARCHAR(2048) NULL,
    cloudinary_public_id VARCHAR(512) NULL,
    cloudinary_resource_type VARCHAR(20) NULL,
    cloudinary_format VARCHAR(20) NULL,
    cloudinary_version BIGINT NULL,
    sha256_hash VARCHAR(64) NULL,
    file_size BIGINT NULL,
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_doc_versions_inst (institution_id, document_id)
);

CREATE TABLE IF NOT EXISTS graduation_letters (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    graduation_ceremony_id CHAR(36) NULL,
    document_number VARCHAR(60) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    award_classification VARCHAR(60) NULL,
    graduation_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    revoked_reason VARCHAR(500) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    issued_by CHAR(36) NULL,
    KEY idx_grad_letters_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS examination_attendance_records (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    examination_schedule_id CHAR(36) NOT NULL,
    examination_permit_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    attendance_status VARCHAR(30) NOT NULL,
    check_in_time TIMESTAMP NULL,
    check_out_time TIMESTAMP NULL,
    verified_by CHAR(36) NULL,
    notes VARCHAR(500) NULL,
    KEY idx_exam_att_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS examination_eligibility_checks (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    examination_permit_id CHAR(36) NOT NULL,
    check_type VARCHAR(40) NOT NULL,
    check_result VARCHAR(30) NOT NULL,
    details VARCHAR(1000) NULL,
    checked_by CHAR(36) NULL,
    checked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_elig_inst (institution_id, examination_permit_id)
);

CREATE TABLE IF NOT EXISTS examination_permit_courses (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    examination_permit_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    course_code VARCHAR(30) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    credit_units INT NULL,
    KEY idx_exam_perm_courses_inst (institution_id, examination_permit_id)
);

CREATE TABLE IF NOT EXISTS examination_permit_verifications (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    examination_permit_id CHAR(36) NOT NULL,
    verification_code VARCHAR(80) NOT NULL,
    verified_by CHAR(36) NULL,
    verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verification_result VARCHAR(30) NOT NULL,
    verifier_ip VARCHAR(60) NULL,
    verifier_user_agent VARCHAR(500) NULL,
    KEY idx_exam_perm_verif_inst (institution_id, examination_permit_id)
);

CREATE TABLE IF NOT EXISTS examination_restrictions (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    examination_session_id CHAR(36) NULL,
    course_unit_id CHAR(36) NULL,
    restriction_type VARCHAR(40) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NULL,
    imposed_by CHAR(36) NOT NULL,
    imposed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lifted_by CHAR(36) NULL,
    lifted_at TIMESTAMP NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    KEY idx_exam_restrict_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS examination_schedules (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    examination_session_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    venue_id CHAR(36) NULL,
    scheduled_start TIMESTAMP NOT NULL,
    scheduled_end TIMESTAMP NOT NULL,
    duration_minutes INT NOT NULL,
    invigilator_ids VARCHAR(1000) NULL,
    status VARCHAR(30) NOT NULL,
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_sched_inst (institution_id, examination_session_id)
);

CREATE TABLE IF NOT EXISTS registration_amendments (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_registration_id CHAR(36) NOT NULL,
    amendment_type VARCHAR(40) NOT NULL,
    previous_value VARCHAR(500) NULL,
    new_value VARCHAR(500) NULL,
    reason VARCHAR(1000) NULL,
    requested_by CHAR(36) NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL,
    KEY idx_reg_amend_inst (institution_id, student_registration_id)
);

CREATE TABLE IF NOT EXISTS registration_approvals (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_registration_id CHAR(36) NOT NULL,
    approval_step VARCHAR(40) NOT NULL,
    approver_role VARCHAR(60) NOT NULL,
    approver_id CHAR(36) NULL,
    status VARCHAR(30) NOT NULL,
    decision_note VARCHAR(1000) NULL,
    decided_at TIMESTAMP NULL,
    KEY idx_reg_approvals_inst (institution_id, student_registration_id)
);

CREATE TABLE IF NOT EXISTS student_programme_enrolments (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    faculty_id CHAR(36) NULL,
    department_id CHAR(36) NULL,
    admission_category VARCHAR(40) NULL,
    study_mode VARCHAR(40) NULL,
    campus_id CHAR(36) NULL,
    year_of_study INT NOT NULL,
    enrolment_date DATE NOT NULL,
    expected_completion_date DATE NULL,
    enrolment_status VARCHAR(30) NOT NULL,
    previous_programme_enrolment_id CHAR(36) NULL,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    KEY idx_stud_prog_enrol_inst (institution_id, student_id)
);

CREATE TABLE IF NOT EXISTS student_registrations (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    programme_enrolment_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    registration_type VARCHAR(40) NOT NULL,
    year_of_study INT NOT NULL,
    registration_status VARCHAR(30) NOT NULL,
    confirmation_reference VARCHAR(60) NULL,
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by CHAR(36) NULL,
    approved_at TIMESTAMP NULL,
    KEY idx_stud_reg_inst (institution_id, student_id)
);
