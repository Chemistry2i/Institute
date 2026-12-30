-- Add the permissions used by the Admissions Officer workspace.
INSERT IGNORE INTO role_permissions (role_name, permission_code) VALUES
('ADMISSIONS_OFFICER', 'admissions:matriculate'),
('ADMISSIONS_OFFICER', 'admissions:report');
