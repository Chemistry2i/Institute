-- V67: Seed permissions and roles for financial clearance, semester registration confirmation, and exam permits

INSERT IGNORE INTO permissions (code, description) VALUES
('finance:clearance', 'Evaluate financial clearance, manage holds, payment plans, and clearance policies'),
('examinations:permits', 'Create examination sessions, evaluate permit eligibility, issue and revoke exam permits'),
('registration:confirm', 'Confirm semester registration and issue registration confirmations');

INSERT IGNORE INTO role_permissions (role_name, permission_code) VALUES
('SUPER_ADMINISTRATOR', 'finance:clearance'),
('SUPER_ADMINISTRATOR', 'examinations:permits'),
('SUPER_ADMINISTRATOR', 'registration:confirm'),
('FINANCE_OFFICER', 'finance:clearance'),
('ACADEMIC_REGISTRAR', 'registration:confirm'),
('ACADEMIC_REGISTRAR', 'examinations:permits'),
('EXAMINATION_OFFICER', 'examinations:permits'),
('DEAN', 'examinations:permits'),
('HEAD_OF_DEPARTMENT', 'registration:confirm');
