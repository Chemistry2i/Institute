-- V133: payroll disbursement audit columns on payroll_periods (approval -> disbursement trail)

ALTER TABLE payroll_periods
    ADD COLUMN disbursement_reference VARCHAR(100) NULL,
    ADD COLUMN disbursed_at TIMESTAMP NULL,
    ADD COLUMN disbursed_by CHAR(36) NULL;
