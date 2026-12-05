CREATE TABLE lecturer_contractual_loads (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    lecturer_id CHAR(36) NOT NULL,
    contractual_contact_hours DECIMAL(8,2) NOT NULL,
    updated_by CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_lecturer_contractual_load
        UNIQUE (institution_id, academic_period_id, lecturer_id),
    CONSTRAINT fk_lecturer_load_period
        FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_lecturer_load_user
        FOREIGN KEY (institution_id, lecturer_id)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_lecturer_load_updated_by
        FOREIGN KEY (institution_id, updated_by)
        REFERENCES user_accounts (institution_id, id)
);
