CREATE TABLE staff_profiles (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    employee_number VARCHAR(30) NOT NULL,
    job_title VARCHAR(100) NOT NULL,
    department VARCHAR(100) NULL,
    employment_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    employment_type VARCHAR(30) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    phone VARCHAR(40) NULL,
    CONSTRAINT pk_staff_profiles PRIMARY KEY (id),
    CONSTRAINT uq_staff_profiles_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_staff_profiles_account UNIQUE (institution_id, account_id),
    CONSTRAINT uq_staff_profiles_employee UNIQUE (institution_id, employee_number),
    CONSTRAINT fk_staff_profiles_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_profiles_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_profiles_employee ON staff_profiles (institution_id, employee_number);

CREATE TABLE staff_status_history (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    previous_status VARCHAR(20) NULL,
    new_status VARCHAR(20) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    actor_user_id CHAR(36) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_staff_status_history PRIMARY KEY (id),
    CONSTRAINT uq_staff_status_history_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_status_history_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_status_history_account FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_status_history_actor FOREIGN KEY (institution_id, actor_user_id) REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_staff_status_history_account ON staff_status_history (institution_id, account_id, changed_at);
