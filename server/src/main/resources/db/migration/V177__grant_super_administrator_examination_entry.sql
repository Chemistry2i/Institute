INSERT IGNORE INTO role_permissions (role_name, permission_code)
VALUES
  ('SUPER_ADMINISTRATOR', 'examinations:read'),
  ('SUPER_ADMINISTRATOR', 'examinations:write');
