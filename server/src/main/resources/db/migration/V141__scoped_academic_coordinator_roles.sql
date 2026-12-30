INSERT IGNORE INTO permissions (code, description) VALUES
('examinations:institution:manage', 'Manage examinations institution-wide as central examinations office'),
('examinations:approve', 'Approve faculty-reviewed examination results'),
('examinations:publish', 'Publish centrally approved examination results'),
('timetabling:read', 'View timetables, rooms, and teaching allocations'),
('timetabling:write', 'Manage timetables and teaching allocations');

INSERT IGNORE INTO roles (name, display_name, description, institution_id) VALUES
('EXAMINATION_COORDINATOR', 'Examination Coordinator', 'Coordinates examinations within an assigned academic scope', NULL),
('TIMETABLE_COORDINATOR', 'Timetable Coordinator', 'Manages timetables within an assigned academic scope', NULL);

INSERT IGNORE INTO role_permissions (role_name, permission_code) VALUES
('EXAMINATION_COORDINATOR', 'dashboard:read'),
('EXAMINATION_COORDINATOR', 'examinations:read'),
('EXAMINATION_COORDINATOR', 'examinations:write'),
('EXAMINATION_COORDINATOR', 'examinations:moderate'),
('TIMETABLE_COORDINATOR', 'dashboard:read'),
('TIMETABLE_COORDINATOR', 'timetabling:read'),
('TIMETABLE_COORDINATOR', 'timetabling:write'),
('EXAMINATION_OFFICER', 'examinations:institution:manage'),
('EXAMINATION_OFFICER', 'examinations:approve'),
('ACADEMIC_REGISTRAR', 'examinations:publish');
