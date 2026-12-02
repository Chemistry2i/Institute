ALTER TABLE students ADD COLUMN account_id CHAR(36) NULL;

ALTER TABLE students
    ADD CONSTRAINT uq_students_institution_account UNIQUE (institution_id, account_id),
    ADD CONSTRAINT fk_students_account
        FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id);

CREATE INDEX ix_students_account ON students (institution_id, account_id);
