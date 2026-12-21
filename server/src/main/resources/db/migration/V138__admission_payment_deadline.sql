-- V138: admission application payment deadline

ALTER TABLE admission_applications
    ADD COLUMN payment_deadline DATE NULL AFTER offer_expires_on;
