-- V134: seed the 12 named institutional roles (CHECK2 updated finance/registration roles)
-- Role names follow the existing role_permissions convention (see V67/V64).

INSERT IGNORE INTO permissions (code, description)
SELECT v.code, v.code FROM (
    SELECT 'finance:read' AS code UNION ALL SELECT 'finance:write' UNION ALL SELECT 'finance:approve'
    UNION ALL SELECT 'finance:clearance' UNION ALL SELECT 'student:sponsor:manage'
    UNION ALL SELECT 'scholarships:write' UNION ALL SELECT 'scholarships:approve'
    UNION ALL SELECT 'admissions:read' UNION ALL SELECT 'admissions:review'
    UNION ALL SELECT 'admissions:offer' UNION ALL SELECT 'admissions:documents:verify'
    UNION ALL SELECT 'admissions:matriculate' UNION ALL SELECT 'registration:read'
    UNION ALL SELECT 'registration:write' UNION ALL SELECT 'registration:confirm'
    UNION ALL SELECT 'documents:read' UNION ALL SELECT 'documents:write' UNION ALL SELECT 'documents:approve'
    UNION ALL SELECT 'graduation:read' UNION ALL SELECT 'graduation:manage' UNION ALL SELECT 'graduation:alumni:manage'
    UNION ALL SELECT 'examinations:read' UNION ALL SELECT 'examinations:write'
    UNION ALL SELECT 'examinations:permits' UNION ALL SELECT 'examinations:moderate'
    UNION ALL SELECT 'learning:read' UNION ALL SELECT 'learning:grade' UNION ALL SELECT 'learning:write'
    UNION ALL SELECT 'teaching:lecturer:self:read' UNION ALL SELECT 'teaching:lecturer:self:write'
    UNION ALL SELECT 'teaching:assignment:manage' UNION ALL SELECT 'attendance:read' UNION ALL SELECT 'attendance:write'
    UNION ALL SELECT 'student:read' UNION ALL SELECT 'staff:read'
    UNION ALL SELECT 'dashboard:read' UNION ALL SELECT 'reports:read'
    UNION ALL SELECT 'governance:read' UNION ALL SELECT 'governance:write' UNION ALL SELECT 'governance:approve'
    UNION ALL SELECT 'approval:act' UNION ALL SELECT 'academic:read' UNION ALL SELECT 'quality:read'
    UNION ALL SELECT 'quality:review' UNION ALL SELECT 'hod:dashboard' UNION ALL SELECT 'dean:dashboard'
) v;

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
-- Admissions Officer: application review, offers, document verification
('ADMISSIONS_OFFICER', 'admissions:read'), ('ADMISSIONS_OFFICER', 'admissions:review'),
('ADMISSIONS_OFFICER', 'admissions:offer'), ('ADMISSIONS_OFFICER', 'admissions:documents:verify'),
('ADMISSIONS_OFFICER', 'documents:read'), ('ADMISSIONS_OFFICER', 'dashboard:read'),
-- Enrolment Officer: matriculation and registration
('ENROLMENT_OFFICER', 'admissions:matriculate'), ('ENROLMENT_OFFICER', 'registration:read'),
('ENROLMENT_OFFICER', 'registration:write'), ('ENROLMENT_OFFICER', 'registration:confirm'),
('ENROLMENT_OFFICER', 'student:read'), ('ENROLMENT_OFFICER', 'dashboard:read'),
-- Registry Officer: registry records and documents
('REGISTRY_OFFICER', 'registration:read'), ('REGISTRY_OFFICER', 'registration:confirm'),
('REGISTRY_OFFICER', 'documents:read'), ('REGISTRY_OFFICER', 'documents:write'),
('REGISTRY_OFFICER', 'student:read'), ('REGISTRY_OFFICER', 'graduation:read'), ('REGISTRY_OFFICER', 'dashboard:read'),
-- Academic Registrar: registration confirmation, exam permits, graduation
('ACADEMIC_REGISTRAR', 'registration:confirm'), ('ACADEMIC_REGISTRAR', 'registration:read'),
('ACADEMIC_REGISTRAR', 'examinations:permits'), ('ACADEMIC_REGISTRAR', 'examinations:read'),
('ACADEMIC_REGISTRAR', 'graduation:manage'), ('ACADEMIC_REGISTRAR', 'graduation:read'),
('ACADEMIC_REGISTRAR', 'student:read'), ('ACADEMIC_REGISTRAR', 'documents:approve'),
('ACADEMIC_REGISTRAR', 'dashboard:read'), ('ACADEMIC_REGISTRAR', 'reports:read'),
-- Examinations Officer: sessions, permits, moderation
('EXAMINATION_OFFICER', 'examinations:read'), ('EXAMINATION_OFFICER', 'examinations:write'),
('EXAMINATION_OFFICER', 'examinations:permits'), ('EXAMINATION_OFFICER', 'examinations:moderate'),
('EXAMINATION_OFFICER', 'dashboard:read'),
-- Lecturer: own teaching, learning gradebook entries, attendance
('LECTURER', 'learning:read'), ('LECTURER', 'learning:grade'), ('LECTURER', 'learning:write'),
('LECTURER', 'teaching:lecturer:self:read'), ('LECTURER', 'teaching:lecturer:self:write'),
('LECTURER', 'attendance:read'), ('LECTURER', 'attendance:write'),
('LECTURER', 'student:read'), ('LECTURER', 'dashboard:read'),
-- Head of Department: departmental coordination and approvals
('HEAD_OF_DEPARTMENT', 'hod:dashboard'), ('HEAD_OF_DEPARTMENT', 'dashboard:read'),
('HEAD_OF_DEPARTMENT', 'governance:read'), ('HEAD_OF_DEPARTMENT', 'governance:write'),
('HEAD_OF_DEPARTMENT', 'approval:act'), ('HEAD_OF_DEPARTMENT', 'academic:read'),
('HEAD_OF_DEPARTMENT', 'staff:read'), ('HEAD_OF_DEPARTMENT', 'registration:confirm'),
('HEAD_OF_DEPARTMENT', 'examinations:read'), ('HEAD_OF_DEPARTMENT', 'quality:read'),
('HEAD_OF_DEPARTMENT', 'reports:read'), ('HEAD_OF_DEPARTMENT', 'student:read'),
('HEAD_OF_DEPARTMENT', 'teaching:assignment:manage'),
-- Dean: school-level oversight and approvals
('DEAN', 'dean:dashboard'), ('DEAN', 'dashboard:read'),
('DEAN', 'governance:read'), ('DEAN', 'governance:write'), ('DEAN', 'governance:approve'),
('DEAN', 'approval:act'), ('DEAN', 'academic:read'), ('DEAN', 'staff:read'),
('DEAN', 'examinations:permits'), ('DEAN', 'quality:review'), ('DEAN', 'quality:read'),
('DEAN', 'reports:read'), ('DEAN', 'student:read'), ('DEAN', 'finance:read'),
-- Graduation Officer: clearance, ceremony, alumni administration
('GRADUATION_OFFICER', 'graduation:read'), ('GRADUATION_OFFICER', 'graduation:manage'),
('GRADUATION_OFFICER', 'graduation:alumni:manage'), ('GRADUATION_OFFICER', 'student:read'),
('GRADUATION_OFFICER', 'documents:read'), ('GRADUATION_OFFICER', 'documents:write'),
('GRADUATION_OFFICER', 'dashboard:read');
