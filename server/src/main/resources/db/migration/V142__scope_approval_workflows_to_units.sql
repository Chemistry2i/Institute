ALTER TABLE approval_workflows
    ADD COLUMN academic_unit_id CHAR(36) NULL,
    ADD CONSTRAINT fk_approval_workflows_unit
        FOREIGN KEY (institution_id, academic_unit_id) REFERENCES academic_units (institution_id, id);

CREATE UNIQUE INDEX uq_approval_workflows_module_unit
    ON approval_workflows (institution_id, module_key, academic_unit_id);
