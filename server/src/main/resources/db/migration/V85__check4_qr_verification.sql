-- Add lookup tokens for QR-verifiable admission letters.
ALTER TABLE admission_applications
    ADD COLUMN admission_letter_verification_code VARCHAR(64) NULL;

CREATE UNIQUE INDEX uk_admission_letter_verification_code
    ON admission_applications (institution_id, admission_letter_verification_code);
