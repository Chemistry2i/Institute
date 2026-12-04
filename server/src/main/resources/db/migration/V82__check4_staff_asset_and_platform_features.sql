CREATE TABLE IF NOT EXISTS distributed_rate_limit_buckets (
    bucket_key VARCHAR(255) PRIMARY KEY,
    window_start_ms BIGINT NOT NULL,
    request_count INT NOT NULL,
    INDEX idx_rate_limit_window (window_start_ms)
);

ALTER TABLE payroll_items
    ADD COLUMN staff_account_id CHAR(36) NULL,
    ADD COLUMN paye_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN pension_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN health_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN overtime_allowance DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN teaching_allowance DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    ADD INDEX idx_payroll_staff_account (institution_id, staff_account_id);

CREATE TABLE IF NOT EXISTS staff_payroll_profiles (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    basic_salary DECIMAL(14,2) NOT NULL,
    fixed_allowances DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    overtime_hourly_rate DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    teaching_allowance DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(12) NOT NULL DEFAULT 'UGX',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_staff_payroll_profile (institution_id, account_id),
    INDEX idx_staff_payroll_active (institution_id, active)
);

ALTER TABLE staff_contracts ADD COLUMN probation_ends_on DATE NULL;
ALTER TABLE procurement_requisitions ADD COLUMN budget_id CHAR(36) NULL;
ALTER TABLE retention_approval_requests
    ADD COLUMN executed_at TIMESTAMP NULL,
    ADD COLUMN deleted_count BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS staff_contract_alerts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    contract_id CHAR(36) NOT NULL,
    alert_type VARCHAR(24) NOT NULL,
    alert_date DATE NOT NULL,
    delivered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_staff_contract_alert (institution_id, contract_id, alert_type, alert_date),
    INDEX idx_staff_contract_alerts (institution_id, alert_date)
);

CREATE TABLE IF NOT EXISTS procurement_goods_receipts (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    purchase_order_id CHAR(36) NOT NULL,
    received_by CHAR(36) NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notes VARCHAR(1000) NOT NULL DEFAULT '',
    INDEX idx_goods_receipt_order (institution_id, purchase_order_id)
);

CREATE TABLE IF NOT EXISTS procurement_goods_receipt_lines (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    goods_receipt_id CHAR(36) NOT NULL,
    purchase_order_line_id CHAR(36) NOT NULL,
    quantity DECIMAL(19,4) NOT NULL,
    INDEX idx_goods_receipt_lines (institution_id, goods_receipt_id)
);

CREATE TABLE IF NOT EXISTS procurement_supplier_invoices (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    purchase_order_id CHAR(36) NOT NULL,
    supplier_id CHAR(36) NOT NULL,
    invoice_number VARCHAR(80) NOT NULL,
    invoice_amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_MATCH',
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    matched_at TIMESTAMP NULL,
    decision_note VARCHAR(1000) NOT NULL DEFAULT '',
    UNIQUE KEY uq_supplier_invoice (institution_id, supplier_id, invoice_number),
    INDEX idx_supplier_invoice_order (institution_id, purchase_order_id, status)
);

CREATE TABLE IF NOT EXISTS procurement_asset_maintenance (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    maintenance_type VARCHAR(30) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    due_on DATE NOT NULL,
    completed_on DATE NULL,
    cost DECIMAL(19,4) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_asset_maintenance_due (institution_id, status, due_on)
);

CREATE TABLE IF NOT EXISTS procurement_asset_depreciation (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    useful_life_years INT NOT NULL,
    residual_value DECIMAL(19,4) NOT NULL DEFAULT 0.00,
    depreciation_method VARCHAR(24) NOT NULL DEFAULT 'STRAIGHT_LINE',
    calculated_through DATE NOT NULL,
    accumulated_depreciation DECIMAL(19,4) NOT NULL,
    net_book_value DECIMAL(19,4) NOT NULL,
    UNIQUE KEY uq_asset_depreciation_cutoff (institution_id, asset_id, calculated_through)
);

CREATE TABLE IF NOT EXISTS procurement_asset_handovers (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    from_account_id CHAR(36) NULL,
    to_account_id CHAR(36) NOT NULL,
    approved_by CHAR(36) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    handed_over_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_asset_handover (institution_id, asset_id, handed_over_at)
);

CREATE TABLE IF NOT EXISTS procurement_asset_disposals (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    asset_id CHAR(36) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    decided_by CHAR(36) NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP NULL,
    INDEX idx_asset_disposal (institution_id, status, created_at)
);

CREATE TABLE IF NOT EXISTS mfa_recovery_codes (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    code_hash CHAR(64) NOT NULL,
    used_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_mfa_recovery_user (institution_id, user_id, used_at)
);

CREATE TABLE IF NOT EXISTS backup_verification_runs (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NULL,
    provider VARCHAR(120) NOT NULL,
    status VARCHAR(24) NOT NULL,
    verified_at TIMESTAMP NOT NULL,
    details VARCHAR(1000) NOT NULL DEFAULT '',
    INDEX idx_backup_verification_status (verified_at, status)
);
