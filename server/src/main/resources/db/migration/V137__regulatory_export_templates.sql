-- V137: configurable regulatory export templates

CREATE TABLE IF NOT EXISTS regulatory_export_templates (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    name VARCHAR(150) NOT NULL,
    pack_type VARCHAR(60) NOT NULL,
    academic_year VARCHAR(30) NULL,
    filters_json TEXT NULL,
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_regulatory_export_templates_name (institution_id, name)
);
