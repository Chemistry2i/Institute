CREATE TABLE general_ledger_journals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    source_id CHAR(36) NOT NULL,
    currency VARCHAR(12) NOT NULL,
    description VARCHAR(240) NOT NULL,
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_general_ledger_journals PRIMARY KEY (id),
    CONSTRAINT uq_gl_journal_source UNIQUE (institution_id, source_type, source_id),
    CONSTRAINT uq_gl_journal_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_gl_journals_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE INDEX ix_gl_journal_posted ON general_ledger_journals (institution_id, posted_at);

ALTER TABLE gl_accounts
    ADD CONSTRAINT uq_gl_accounts_tenant_id UNIQUE (institution_id, id);

CREATE TABLE general_ledger_lines (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    journal_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    debit DECIMAL(19,4) NOT NULL DEFAULT 0,
    credit DECIMAL(19,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_general_ledger_lines PRIMARY KEY (id),
    CONSTRAINT fk_gl_lines_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_gl_lines_journal FOREIGN KEY (institution_id, journal_id)
        REFERENCES general_ledger_journals (institution_id, id),
    CONSTRAINT fk_gl_lines_account FOREIGN KEY (institution_id, account_id)
        REFERENCES gl_accounts (institution_id, id),
    CONSTRAINT ck_gl_line_one_side CHECK (
        (debit > 0 AND credit = 0) OR (credit > 0 AND debit = 0)
    )
);

CREATE INDEX ix_gl_lines_journal ON general_ledger_lines (institution_id, journal_id);
CREATE INDEX ix_gl_lines_account ON general_ledger_lines (institution_id, account_id);

INSERT INTO gl_accounts
    (id, institution_id, account_code, account_name, account_type, currency, balance, active)
SELECT UUID(), source.institution_id, CONCAT(accounts.prefix, source.currency),
       CONCAT(accounts.account_name, source.currency),
       accounts.account_type, source.currency, 0.00, TRUE
FROM (SELECT DISTINCT institution_id, currency FROM ledger_entries) source
CROSS JOIN (
    SELECT '1000-AR-' AS prefix, 'Student receivables ' AS account_name, 'ASSET' AS account_type
    UNION ALL SELECT '1010-CASH-', 'Cash and bank ', 'ASSET'
    UNION ALL SELECT '4000-TUITION-', 'Tuition and fee revenue ', 'REVENUE'
    UNION ALL SELECT '4010-FINES-', 'Fines and charges revenue ', 'REVENUE'
    UNION ALL SELECT '4020-OTHER-', 'Other finance revenue ', 'REVENUE'
    UNION ALL SELECT '5010-WAIVERS-', 'Scholarships and waivers ', 'EXPENSE'
    UNION ALL SELECT '5020-REFUNDS-', 'Refund expense ', 'EXPENSE'
) accounts
WHERE NOT EXISTS (
    SELECT 1 FROM gl_accounts existing
    WHERE existing.institution_id = source.institution_id
      AND existing.account_code = CONCAT(accounts.prefix, source.currency)
);

INSERT INTO general_ledger_journals
    (id, institution_id, source_type, source_id, currency, description, posted_at)
SELECT UUID(), entry.institution_id, 'LEGACY_LEDGER', entry.id,
       entry.currency, LEFT(CONCAT(entry.description, ' [', entry.source_type, '/', entry.source_id, ']'), 240),
       entry.posted_at
FROM ledger_entries entry;

INSERT INTO general_ledger_lines
    (id, institution_id, journal_id, account_id, debit, credit)
SELECT UUID(), entry.institution_id, journal.id, debit_account.id, entry.amount, 0
FROM ledger_entries entry
JOIN general_ledger_journals journal
  ON journal.institution_id = entry.institution_id
 AND journal.source_type = 'LEGACY_LEDGER'
 AND journal.source_id = entry.id
JOIN gl_accounts debit_account
  ON debit_account.institution_id = entry.institution_id
 AND debit_account.account_code = CASE
    WHEN entry.entry_type = 'CREDIT' AND entry.source_type = 'ADJUSTMENT'
        THEN CONCAT('5010-WAIVERS-', entry.currency)
    WHEN entry.entry_type = 'CREDIT' THEN CONCAT('1010-CASH-', entry.currency)
    WHEN entry.source_type = 'REFUND' THEN CONCAT('5020-REFUNDS-', entry.currency)
    ELSE CONCAT('1000-AR-', entry.currency)
 END
UNION ALL
SELECT UUID(), entry.institution_id, journal.id, credit_account.id, 0, entry.amount
FROM ledger_entries entry
JOIN general_ledger_journals journal
  ON journal.institution_id = entry.institution_id
 AND journal.source_type = 'LEGACY_LEDGER'
 AND journal.source_id = entry.id
JOIN gl_accounts credit_account
  ON credit_account.institution_id = entry.institution_id
 AND credit_account.account_code = CASE
    WHEN entry.entry_type = 'CREDIT' AND entry.source_type = 'ADJUSTMENT'
        THEN CONCAT('1000-AR-', entry.currency)
    WHEN entry.entry_type = 'CREDIT' THEN CONCAT('1000-AR-', entry.currency)
    WHEN entry.source_type IN ('PAYMENT_REVERSAL', 'REFUND')
        THEN CONCAT('1010-CASH-', entry.currency)
    WHEN entry.source_type = 'LIBRARY_FINE' THEN CONCAT('4010-FINES-', entry.currency)
    WHEN entry.source_type = 'INVOICE' THEN CONCAT('4000-TUITION-', entry.currency)
    ELSE CONCAT('4020-OTHER-', entry.currency)
 END;

CREATE TABLE graduation_department_clearances (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    candidate_id CHAR(36) NOT NULL,
    department_code VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    note VARCHAR(1200) NULL,
    reviewed_by CHAR(36) NULL,
    reviewed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_graduation_department_clearances PRIMARY KEY (id),
    CONSTRAINT uq_grad_department_clearance UNIQUE (institution_id, candidate_id, department_code),
    CONSTRAINT fk_grad_clearance_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_grad_clearance_candidate FOREIGN KEY (institution_id, candidate_id)
        REFERENCES graduation_candidates (institution_id, id)
);

CREATE INDEX ix_grad_clearance_candidate ON graduation_department_clearances (institution_id, candidate_id);

ALTER TABLE payment_plan_instalments
    ADD COLUMN reminder_7_sent_at TIMESTAMP NULL,
    ADD COLUMN reminder_1_sent_at TIMESTAMP NULL;
