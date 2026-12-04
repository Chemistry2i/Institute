package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_versions")
public class DocumentVersion extends InstitutionScopedEntity {
    @Column(name = "document_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID documentId;

    @Column(name = "document_type", nullable = false, length = 60)
    private String documentType;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "storage_key", length = 80)
    private String storageKey;

    @Column(name = "storage_url", length = 2048)
    private String storageUrl;

    @Column(name = "cloudinary_public_id", length = 512)
    private String cloudinaryPublicId;

    @Column(name = "cloudinary_resource_type", length = 20)
    private String cloudinaryResourceType;

    @Column(name = "cloudinary_format", length = 20)
    private String cloudinaryFormat;

    @Column(name = "cloudinary_version")
    private Long cloudinaryVersion;

    @Column(name = "sha256_hash", length = 64)
    private String sha256Hash;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DocumentVersion() {}

    public DocumentVersion(UUID documentId, String documentType, int versionNumber,
                           String documentNumber, String verificationCode, String status,
                           String storageKey, String storageUrl, String cloudinaryPublicId,
                           String cloudinaryResourceType, String cloudinaryFormat, long cloudinaryVersion,
                           String sha256Hash, long fileSize, UUID createdBy) {
        this.documentId = documentId;
        this.documentType = documentType;
        this.versionNumber = versionNumber;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.status = status;
        this.storageKey = storageKey;
        this.storageUrl = storageUrl;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.cloudinaryResourceType = cloudinaryResourceType;
        this.cloudinaryFormat = cloudinaryFormat;
        this.cloudinaryVersion = cloudinaryVersion;
        this.sha256Hash = sha256Hash;
        this.fileSize = fileSize;
        this.createdBy = createdBy;
    }

    public UUID getDocumentId() { return documentId; }
    public String getDocumentType() { return documentType; }
    public int getVersionNumber() { return versionNumber; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public String getStatus() { return status; }
    public String getStorageKey() { return storageKey; }
    public String getStorageUrl() { return storageUrl; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryFormat() { return cloudinaryFormat; }
    public Long getCloudinaryVersion() { return cloudinaryVersion; }
    public String getSha256Hash() { return sha256Hash; }
    public Long getFileSize() { return fileSize; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}