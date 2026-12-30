INSERT IGNORE INTO permissions (code, description)
VALUES ('teaching:assignment:manage', 'Assign lecturers and tutors within the current academic-unit scope');

INSERT IGNORE INTO role_permissions (role_name, permission_code)
SELECT 'DEAN', 'teaching:assignment:manage'
WHERE EXISTS (SELECT 1 FROM roles WHERE name = 'DEAN');

INSERT IGNORE INTO role_permissions (role_name, permission_code)
SELECT 'HEAD_OF_DEPARTMENT', 'teaching:assignment:manage'
WHERE EXISTS (SELECT 1 FROM roles WHERE name = 'HEAD_OF_DEPARTMENT');
