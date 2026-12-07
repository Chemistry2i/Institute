ALTER TABLE admission_applications
    ADD COLUMN has_disability BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN disability_details VARCHAR(1000) NULL;
