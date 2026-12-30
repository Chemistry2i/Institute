ALTER TABLE approval_workflows
    ADD COLUMN version INT NOT NULL DEFAULT 1;

ALTER TABLE approval_workflow_steps
    ADD COLUMN workflow_version INT NOT NULL DEFAULT 1;

ALTER TABLE approval_instances
    ADD COLUMN workflow_version INT NOT NULL DEFAULT 1;

CREATE INDEX idx_approval_steps_workflow_version
    ON approval_workflow_steps (institution_id, workflow_id, workflow_version, step_order);
