ALTER TABLE admission_eligibility_criteria
  ADD COLUMN workflow_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
  ADD COLUMN proposal_role VARCHAR(24),
  ADD COLUMN proposed_by CHAR(36),
  ADD COLUMN proposed_at TIMESTAMP NULL,
  ADD COLUMN endorsed_by CHAR(36),
  ADD COLUMN endorsed_at TIMESTAMP NULL,
  ADD COLUMN reviewed_by CHAR(36),
  ADD COLUMN reviewed_at TIMESTAMP NULL,
  ADD COLUMN review_note VARCHAR(1000),
  ADD COLUMN requirement_notes VARCHAR(3000) NULL;

UPDATE admission_eligibility_criteria
SET workflow_status = CASE WHEN approved = TRUE THEN 'APPROVED' ELSE 'DRAFT' END;

CREATE INDEX ix_admission_criteria_workflow
  ON admission_eligibility_criteria (institution_id, workflow_status, intake, programme_id);

ALTER TABLE application_evaluations
  ADD COLUMN programme_rank INT NULL,
  ADD COLUMN selection_status VARCHAR(32) NOT NULL DEFAULT 'NOT_RANKED';

INSERT IGNORE INTO permissions (code, description) VALUES
  ('admissions:criteria:propose', 'Draft and submit programme admission criteria within the active academic leadership scope'),
  ('admissions:criteria:review', 'Review and decide on programme admission criteria proposals'),
  ('teaching:scope:read', 'View timetable sessions and lecturer workload within the active academic leadership scope');

INSERT IGNORE INTO role_permissions (role_name, permission_code)
SELECT roles.name, 'admissions:criteria:propose'
FROM roles
WHERE roles.name IN ('DEAN', 'DEPUTY_DEAN', 'HEAD_OF_DEPARTMENT');

INSERT IGNORE INTO role_permissions (role_name, permission_code)
SELECT roles.name, 'teaching:scope:read'
FROM roles
WHERE roles.name IN ('DEAN', 'DEPUTY_DEAN', 'HEAD_OF_DEPARTMENT');

INSERT IGNORE INTO role_permissions (role_name, permission_code)
SELECT roles.name, 'admissions:criteria:review'
FROM roles
WHERE roles.name = 'ADMISSIONS_OFFICER';
