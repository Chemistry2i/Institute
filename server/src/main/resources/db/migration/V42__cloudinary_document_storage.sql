ALTER TABLE admission_documents
    ADD COLUMN storage_url VARCHAR(2048) NULL,
    ADD COLUMN cloudinary_public_id VARCHAR(512) NULL,
    ADD COLUMN cloudinary_resource_type VARCHAR(20) NULL,
    ADD COLUMN cloudinary_format VARCHAR(20) NULL,
    ADD COLUMN cloudinary_version BIGINT NULL;

ALTER TABLE student_documents
    ADD COLUMN storage_url VARCHAR(2048) NULL,
    ADD COLUMN cloudinary_public_id VARCHAR(512) NULL,
    ADD COLUMN cloudinary_resource_type VARCHAR(20) NULL,
    ADD COLUMN cloudinary_format VARCHAR(20) NULL,
    ADD COLUMN cloudinary_version BIGINT NULL;

ALTER TABLE issued_documents
    ADD COLUMN storage_url VARCHAR(2048) NULL,
    ADD COLUMN cloudinary_public_id VARCHAR(512) NULL,
    ADD COLUMN cloudinary_resource_type VARCHAR(20) NULL,
    ADD COLUMN cloudinary_format VARCHAR(20) NULL,
    ADD COLUMN cloudinary_version BIGINT NULL;
