CREATE TABLE academic_units (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    unit_type VARCHAR(20) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(120) NOT NULL,
    parent_unit_id CHAR(36) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_academic_units PRIMARY KEY (id),
    CONSTRAINT uq_academic_units_institution_id UNIQUE (institution_id, id),
    CONSTRAINT uq_academic_units_institution_type_code UNIQUE (institution_id, unit_type, code),
    CONSTRAINT fk_academic_units_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_academic_units_parent_tenant FOREIGN KEY (institution_id, parent_unit_id)
        REFERENCES academic_units (institution_id, id)
);

CREATE INDEX ix_academic_units_institution_type ON academic_units (institution_id, unit_type, active);

ALTER TABLE programmes ADD COLUMN department_id CHAR(36) NULL;
ALTER TABLE programmes
    ADD CONSTRAINT fk_programmes_department_tenant
    FOREIGN KEY (institution_id, department_id) REFERENCES academic_units (institution_id, id);

CREATE INDEX ix_programmes_institution_department ON programmes (institution_id, department_id);
