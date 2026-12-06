ALTER TABLE staff_hiring_applications
    ADD COLUMN access_role_names VARCHAR(1000) NULL,
    ADD COLUMN access_roles_assigned_by CHAR(36) NULL;
