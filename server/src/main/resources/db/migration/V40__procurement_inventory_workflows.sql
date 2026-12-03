ALTER TABLE campuses
    ADD CONSTRAINT uq_campuses_tenant_id UNIQUE (institution_id, id);

CREATE TABLE procurement_suppliers (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    name VARCHAR(180) NOT NULL,
    registration_number VARCHAR(80),
    tax_number VARCHAR(80),
    contact_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    address VARCHAR(300) NOT NULL,
    compliance_expires_on DATE,
    notes VARCHAR(1200) NOT NULL DEFAULT '',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_REVIEW',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_suppliers PRIMARY KEY (id),
    CONSTRAINT uq_procurement_suppliers_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_suppliers_name UNIQUE (institution_id, name),
    CONSTRAINT fk_procurement_suppliers_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX ix_procurement_suppliers_status ON procurement_suppliers (institution_id, status, name);

CREATE TABLE procurement_inventory_items (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    item_code VARCHAR(48) NOT NULL,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(80) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    campus_id CHAR(36) NOT NULL,
    quantity_on_hand DECIMAL(19,4) NOT NULL DEFAULT 0,
    reorder_level DECIMAL(19,4) NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_inventory_items PRIMARY KEY (id),
    CONSTRAINT uq_procurement_inventory_items_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_inventory_items_code UNIQUE (institution_id, item_code),
    CONSTRAINT fk_procurement_inventory_items_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_inventory_items_campus FOREIGN KEY (institution_id, campus_id)
        REFERENCES campuses (institution_id, id),
    CONSTRAINT ck_procurement_inventory_items_quantities CHECK (quantity_on_hand >= 0 AND reorder_level >= 0)
);
CREATE INDEX ix_procurement_inventory_items_name ON procurement_inventory_items (institution_id, active, name);

CREATE TABLE procurement_requisitions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    requisition_number VARCHAR(32) NOT NULL,
    department_id CHAR(36) NOT NULL,
    requested_by CHAR(36) NOT NULL,
    purpose VARCHAR(1000) NOT NULL,
    needed_by DATE NOT NULL,
    decision_note VARCHAR(1200) NOT NULL DEFAULT '',
    decided_by CHAR(36),
    decided_at TIMESTAMP,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_requisitions PRIMARY KEY (id),
    CONSTRAINT uq_procurement_requisitions_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_requisitions_number UNIQUE (institution_id, requisition_number),
    CONSTRAINT fk_procurement_requisitions_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_requisitions_department FOREIGN KEY (institution_id, department_id)
        REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_procurement_requisitions_requester FOREIGN KEY (institution_id, requested_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_procurement_requisitions_decider FOREIGN KEY (institution_id, decided_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_procurement_requisitions_status ON procurement_requisitions (institution_id, status, created_at);

CREATE TABLE procurement_requisition_lines (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    requisition_id CHAR(36) NOT NULL,
    line_number INTEGER NOT NULL,
    inventory_item_id CHAR(36),
    item_description VARCHAR(240) NOT NULL,
    quantity DECIMAL(19,4) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    estimated_unit_cost DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_requisition_lines PRIMARY KEY (id),
    CONSTRAINT uq_procurement_requisition_lines_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_requisition_lines_order UNIQUE (institution_id, requisition_id, line_number),
    CONSTRAINT fk_procurement_requisition_lines_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_requisition_lines_requisition FOREIGN KEY (institution_id, requisition_id)
        REFERENCES procurement_requisitions (institution_id, id),
    CONSTRAINT fk_procurement_requisition_lines_inventory FOREIGN KEY (institution_id, inventory_item_id)
        REFERENCES procurement_inventory_items (institution_id, id),
    CONSTRAINT ck_procurement_requisition_lines_amounts CHECK (quantity > 0 AND estimated_unit_cost >= 0)
);
CREATE INDEX ix_procurement_requisition_lines_requisition
    ON procurement_requisition_lines (institution_id, requisition_id);

CREATE TABLE procurement_purchase_orders (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    order_number VARCHAR(32) NOT NULL,
    requisition_id CHAR(36) NOT NULL,
    supplier_id CHAR(36) NOT NULL,
    created_by CHAR(36) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    expected_on DATE,
    notes VARCHAR(1200) NOT NULL DEFAULT '',
    ordered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'ORDERED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_purchase_orders PRIMARY KEY (id),
    CONSTRAINT uq_procurement_purchase_orders_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_purchase_orders_number UNIQUE (institution_id, order_number),
    CONSTRAINT uq_procurement_purchase_orders_requisition UNIQUE (institution_id, requisition_id),
    CONSTRAINT fk_procurement_purchase_orders_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_purchase_orders_requisition FOREIGN KEY (institution_id, requisition_id)
        REFERENCES procurement_requisitions (institution_id, id),
    CONSTRAINT fk_procurement_purchase_orders_supplier FOREIGN KEY (institution_id, supplier_id)
        REFERENCES procurement_suppliers (institution_id, id),
    CONSTRAINT fk_procurement_purchase_orders_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_procurement_purchase_orders_status
    ON procurement_purchase_orders (institution_id, status, ordered_at);

CREATE TABLE procurement_purchase_order_lines (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    purchase_order_id CHAR(36) NOT NULL,
    line_number INTEGER NOT NULL,
    requisition_line_id CHAR(36) NOT NULL,
    inventory_item_id CHAR(36),
    item_description VARCHAR(240) NOT NULL,
    quantity DECIMAL(19,4) NOT NULL,
    unit_of_measure VARCHAR(32) NOT NULL,
    unit_cost DECIMAL(19,4) NOT NULL,
    received_quantity DECIMAL(19,4) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_purchase_order_lines PRIMARY KEY (id),
    CONSTRAINT uq_procurement_purchase_order_lines_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_purchase_order_lines_requisition_line
        UNIQUE (institution_id, purchase_order_id, requisition_line_id),
    CONSTRAINT uq_procurement_purchase_order_lines_order
        UNIQUE (institution_id, purchase_order_id, line_number),
    CONSTRAINT fk_procurement_purchase_order_lines_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_purchase_order_lines_order FOREIGN KEY (institution_id, purchase_order_id)
        REFERENCES procurement_purchase_orders (institution_id, id),
    CONSTRAINT fk_procurement_purchase_order_lines_requisition_line FOREIGN KEY (institution_id, requisition_line_id)
        REFERENCES procurement_requisition_lines (institution_id, id),
    CONSTRAINT fk_procurement_purchase_order_lines_inventory FOREIGN KEY (institution_id, inventory_item_id)
        REFERENCES procurement_inventory_items (institution_id, id),
    CONSTRAINT ck_procurement_purchase_order_lines_amounts
        CHECK (quantity > 0 AND unit_cost >= 0 AND received_quantity >= 0 AND received_quantity <= quantity)
);
CREATE INDEX ix_procurement_purchase_order_lines_order
    ON procurement_purchase_order_lines (institution_id, purchase_order_id);

CREATE TABLE procurement_stock_movements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    inventory_item_id CHAR(36) NOT NULL,
    type VARCHAR(20) NOT NULL,
    quantity_change DECIMAL(19,4) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    department_id CHAR(36),
    issued_to CHAR(36),
    related_order_id CHAR(36),
    recorded_by CHAR(36) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_stock_movements PRIMARY KEY (id),
    CONSTRAINT uq_procurement_stock_movements_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_procurement_stock_movements_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_stock_movements_inventory FOREIGN KEY (institution_id, inventory_item_id)
        REFERENCES procurement_inventory_items (institution_id, id),
    CONSTRAINT fk_procurement_stock_movements_department FOREIGN KEY (institution_id, department_id)
        REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_procurement_stock_movements_staff FOREIGN KEY (institution_id, issued_to)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_procurement_stock_movements_order FOREIGN KEY (institution_id, related_order_id)
        REFERENCES procurement_purchase_orders (institution_id, id),
    CONSTRAINT fk_procurement_stock_movements_recorder FOREIGN KEY (institution_id, recorded_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_procurement_stock_movements_type_quantity CHECK (
        (type = 'ISSUE' AND quantity_change < 0 AND department_id IS NOT NULL)
        OR (type = 'RECEIPT' AND quantity_change > 0 AND related_order_id IS NOT NULL)
        OR (type = 'OPENING_BALANCE' AND quantity_change > 0)
        OR (type = 'ADJUSTMENT' AND quantity_change <> 0 AND department_id IS NULL AND issued_to IS NULL)
    )
);
CREATE INDEX ix_procurement_stock_movements_item
    ON procurement_stock_movements (institution_id, inventory_item_id, recorded_at);

CREATE TABLE procurement_assets (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    asset_tag VARCHAR(48) NOT NULL,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(80) NOT NULL,
    serial_number VARCHAR(100),
    campus_id CHAR(36) NOT NULL,
    department_id CHAR(36) NOT NULL,
    assigned_to CHAR(36),
    inventory_item_id CHAR(36),
    acquired_on DATE NOT NULL,
    acquisition_cost DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    notes VARCHAR(1000) NOT NULL DEFAULT '',
    status VARCHAR(20) NOT NULL DEFAULT 'IN_SERVICE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_procurement_assets PRIMARY KEY (id),
    CONSTRAINT uq_procurement_assets_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_procurement_assets_tag UNIQUE (institution_id, asset_tag),
    CONSTRAINT fk_procurement_assets_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_procurement_assets_campus FOREIGN KEY (institution_id, campus_id)
        REFERENCES campuses (institution_id, id),
    CONSTRAINT fk_procurement_assets_department FOREIGN KEY (institution_id, department_id)
        REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_procurement_assets_assignee FOREIGN KEY (institution_id, assigned_to)
        REFERENCES staff_profiles (institution_id, account_id),
    CONSTRAINT fk_procurement_assets_inventory FOREIGN KEY (institution_id, inventory_item_id)
        REFERENCES procurement_inventory_items (institution_id, id),
    CONSTRAINT ck_procurement_assets_cost CHECK (acquisition_cost >= 0)
);
CREATE INDEX ix_procurement_assets_status ON procurement_assets (institution_id, status, name);
