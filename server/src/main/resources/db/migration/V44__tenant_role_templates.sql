ALTER TABLE roles ADD COLUMN institution_id CHAR(36);
ALTER TABLE roles ADD COLUMN display_name VARCHAR(50);

UPDATE roles SET display_name = REPLACE(name, '_', ' ') WHERE display_name IS NULL;

ALTER TABLE roles MODIFY COLUMN display_name VARCHAR(50) NOT NULL;
ALTER TABLE roles ADD CONSTRAINT fk_roles_institution
    FOREIGN KEY (institution_id) REFERENCES institutions (id);
ALTER TABLE roles ADD CONSTRAINT uq_roles_institution_display_name
    UNIQUE (institution_id, display_name);

CREATE INDEX ix_roles_institution ON roles (institution_id);
