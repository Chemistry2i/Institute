-- Check5 finance/procurement/payroll gap entities.
-- The tables below were first created by V88__remaining_gap_schema.sql with legacy
-- generic-workspace columns. The CREATE statements match the new JPA entities exactly
-- (used on databases where V88 tables are absent); the ALTER statements add the entity
-- columns to the pre-existing V88 tables and relax legacy NOT NULL columns that the
-- entities do not map, so Hibernate schema validation (ddl-auto=validate) passes.

CREATE TABLE IF NOT EXISTS budget_allocations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    budget_id CHAR(36) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    unit_or_department VARCHAR(160) NOT NULL,
    allocated_amount DECIMAL(16,2) NOT NULL,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    approved_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS budget_revisions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    budget_id CHAR(36) NOT NULL,
    previous_amount DECIMAL(16,2) NOT NULL,
    new_amount DECIMAL(16,2) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    approved_by CHAR(36) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS procurement_plans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    department VARCHAR(160) NOT NULL,
    estimated_value DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    prepared_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS supplier_quotations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    supplier_id CHAR(36) NOT NULL,
    requisition_id CHAR(36) NULL,
    quotation_reference VARCHAR(100) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    validity_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS supplier_payments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    supplier_invoice_id CHAR(36) NOT NULL,
    purchase_order_id CHAR(36) NOT NULL,
    amount_paid DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    payment_date DATE NOT NULL,
    payment_reference VARCHAR(100) NOT NULL,
    paid_by CHAR(36) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'RECORDED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS payroll_periods (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    period_label VARCHAR(80) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    pay_date DATE NOT NULL,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    payroll_run_id CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS payroll_approvals (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payroll_period_id CHAR(36) NOT NULL,
    approver_id CHAR(36) NOT NULL,
    decision VARCHAR(30) NOT NULL,
    `comment` VARCHAR(1000) NULL,
    decided_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS payslips (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    payroll_item_id CHAR(36) NOT NULL,
    payroll_period_id CHAR(36) NULL,
    staff_account_id CHAR(36) NOT NULL,
    net_pay DECIMAL(16,2) NOT NULL,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pdf_storage_key VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

-- Columns added by the new entities on top of the V88 tables.

ALTER TABLE budget_allocations
    ADD COLUMN academic_year VARCHAR(30) NOT NULL DEFAULT '',
    ADD COLUMN unit_or_department VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN allocated_amount DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    ADD COLUMN approved_by CHAR(36) NULL,
    MODIFY COLUMN cost_centre VARCHAR(100) NULL,
    MODIFY COLUMN amount DECIMAL(18,2) NULL,
    MODIFY COLUMN fiscal_period VARCHAR(30) NULL;

ALTER TABLE budget_revisions
    ADD COLUMN new_amount DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN requested_by CHAR(36) NULL,
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    MODIFY COLUMN revised_amount DECIMAL(18,2) NULL;

UPDATE budget_revisions SET new_amount = revised_amount WHERE revised_amount IS NOT NULL;

ALTER TABLE procurement_plans
    ADD COLUMN code VARCHAR(32) NOT NULL DEFAULT '',
    ADD COLUMN title VARCHAR(200) NOT NULL DEFAULT '',
    ADD COLUMN academic_year VARCHAR(30) NOT NULL DEFAULT '',
    ADD COLUMN department VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN estimated_value DECIMAL(19,4) NOT NULL DEFAULT 0,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    ADD COLUMN prepared_by CHAR(36) NULL,
    MODIFY COLUMN plan_name VARCHAR(150) NULL,
    MODIFY COLUMN fiscal_year VARCHAR(20) NULL;

UPDATE procurement_plans SET title = plan_name, academic_year = fiscal_year
WHERE plan_name IS NOT NULL OR fiscal_year IS NOT NULL;

ALTER TABLE supplier_quotations
    ADD COLUMN requisition_id CHAR(36) NULL,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    ADD COLUMN validity_date DATE NULL,
    ADD COLUMN submitted_at TIMESTAMP NULL;

UPDATE supplier_quotations SET validity_date = valid_until, submitted_at = created_at
WHERE valid_until IS NOT NULL OR submitted_at IS NULL;

ALTER TABLE supplier_payments
    ADD COLUMN purchase_order_id CHAR(36) NULL,
    ADD COLUMN amount_paid DECIMAL(19,4) NOT NULL DEFAULT 0,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    ADD COLUMN payment_date DATE NULL,
    ADD COLUMN paid_by CHAR(36) NULL,
    MODIFY COLUMN supplier_id CHAR(36) NULL,
    MODIFY COLUMN amount DECIMAL(18,2) NULL;

UPDATE supplier_payments SET amount_paid = amount, payment_date = DATE(paid_at)
WHERE amount IS NOT NULL OR paid_at IS NOT NULL;

ALTER TABLE payroll_periods
    ADD COLUMN period_label VARCHAR(80) NOT NULL DEFAULT '',
    ADD COLUMN pay_date DATE NULL,
    ADD COLUMN currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    ADD COLUMN payroll_run_id CHAR(36) NULL,
    MODIFY COLUMN period_name VARCHAR(30) NULL;

UPDATE payroll_periods SET period_label = period_name, pay_date = period_end
WHERE period_name IS NOT NULL;

ALTER TABLE payroll_approvals
    ADD COLUMN `comment` VARCHAR(1000) NULL;

UPDATE payroll_approvals SET `comment` = decision_notes WHERE decision_notes IS NOT NULL;

ALTER TABLE payslips
    ADD COLUMN payroll_item_id CHAR(36) NULL,
    ADD COLUMN payroll_period_id CHAR(36) NULL,
    ADD COLUMN staff_account_id CHAR(36) NULL,
    ADD COLUMN net_pay DECIMAL(16,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    ADD COLUMN generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN pdf_storage_key VARCHAR(500) NULL,
    ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN payroll_record_id CHAR(36) NULL,
    MODIFY COLUMN document_number VARCHAR(80) NULL;

UPDATE payslips SET generated_at = issued_at, pdf_storage_key = storage_key
WHERE issued_at IS NOT NULL OR storage_key IS NOT NULL;
