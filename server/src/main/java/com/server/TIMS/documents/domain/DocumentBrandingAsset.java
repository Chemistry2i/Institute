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
@Table(name = "document_branding_assets")
public class DocumentBrandingAsset extends InstitutionScopedEntity {
    @Column(name = "storage_key", nullable = false, unique = true, length = 80)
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

    @Column(name = "content_type", nullable = false, length = 40)
    private String contentType;

    @Column(name = "sha256_hash", nullable = false, length = 64)
    private String sha256Hash;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "uploaded_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();

    protected DocumentBrandingAsset() {
    }

    public DocumentBrandingAsset(String storageKey, String storageUrl, String cloudinaryPublicId,
                                 String cloudinaryResourceType, String cloudinaryFormat,
                                 Long cloudinaryVersion, String contentType, String sha256Hash,
                                 long fileSize, UUID uploadedBy) {
        this.storageKey = storageKey;
        this.storageUrl = storageUrl;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.cloudinaryResourceType = cloudinaryResourceType;
        this.cloudinaryFormat = cloudinaryFormat;
        this.cloudinaryVersion = cloudinaryVersion;
        this.contentType = contentType;
        this.sha256Hash = sha256Hash;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
    }

    public String getStorageKey() { return storageKey; }
    public String getStorageUrl() { return storageUrl; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryFormat() { return cloudinaryFormat; }
    public Long getCloudinaryVersion() { return cloudinaryVersion; }
    public String getContentType() { return contentType; }
    public String getSha256Hash() { return sha256Hash; }
    public long getFileSize() { return fileSize; }
    public UUID getUploadedBy() { return uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
}
