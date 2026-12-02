ALTER TABLE payment_receipts
    ADD COLUMN payer_account_id CHAR(36) NULL;

ALTER TABLE payment_receipts
    ADD CONSTRAINT fk_payment_receipts_payer
        FOREIGN KEY (institution_id, payer_account_id) REFERENCES user_accounts (institution_id, id);

CREATE INDEX ix_payment_receipts_payer_student
    ON payment_receipts (institution_id, payer_account_id, student_id);
