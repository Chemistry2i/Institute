-- V138: create the 5 named institutional roles missing from `roles` (V134 grants failed FK) and seed their permissions
-- Role rows follow the existing roles(name, description, display_name, institution_id) convention.

INSERT IGNORE INTO roles (name, description, display_name, institution_id) VALUES
('BURSAR', 'Institutional finance oversight and approval', 'Bursar', NULL),
('FINANCE_CLEARANCE_OFFICER', 'Finance clearance evaluation and holds', 'Finance Clearance Officer', NULL),
('SPONSORSHIP_OFFICER', 'Sponsor-funded awards and disbursements', 'Sponsorship Officer', NULL),
('ENROLMENT_OFFICER', 'Matriculation and registration', 'Enrolment Officer', NULL),
('REGISTRY_OFFICER', 'Registry records and documents', 'Registry Officer', NULL);

INSERT IGNORE INTO role_permissions (role_name, permission_code) VALUES
-- Bursar: institutional finance oversight and approval
('BURSAR', 'finance:read'), ('BURSAR', 'finance:write'), ('BURSAR', 'finance:approve'),
('BURSAR', 'finance:clearance'), ('BURSAR', 'dashboard:read'), ('BURSAR', 'reports:read'),
-- Finance Clearance Officer: clearance evaluation and holds
('FINANCE_CLEARANCE_OFFICER', 'finance:read'), ('FINANCE_CLEARANCE_OFFICER', 'finance:clearance'),
('FINANCE_CLEARANCE_OFFICER', 'student:read'), ('FINANCE_CLEARANCE_OFFICER', 'dashboard:read'),
-- Sponsorship Officer: sponsor-funded awards and disbursements
('SPONSORSHIP_OFFICER', 'finance:read'), ('SPONSORSHIP_OFFICER', 'student:sponsor:manage'),
('SPONSORSHIP_OFFICER', 'scholarships:write'), ('SPONSORSHIP_OFFICER', 'scholarships:approve'),
('SPONSORSHIP_OFFICER', 'student:read'), ('SPONSORSHIP_OFFICER', 'dashboard:read'),
-- Enrolment Officer: matriculation and registration
('ENROLMENT_OFFICER', 'admissions:matriculate'), ('ENROLMENT_OFFICER', 'registration:read'),
('ENROLMENT_OFFICER', 'registration:write'), ('ENROLMENT_OFFICER', 'registration:confirm'),
('ENROLMENT_OFFICER', 'student:read'), ('ENROLMENT_OFFICER', 'dashboard:read'),
-- Registry Officer: registry records and documents
('REGISTRY_OFFICER', 'registration:read'), ('REGISTRY_OFFICER', 'registration:confirm'),
('REGISTRY_OFFICER', 'documents:read'), ('REGISTRY_OFFICER', 'documents:write'),
('REGISTRY_OFFICER', 'student:read'), ('REGISTRY_OFFICER', 'graduation:read'), ('REGISTRY_OFFICER', 'dashboard:read');
