package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_attachments")
public class ApprovalAttachment extends InstitutionScopedEntity {
    @Column(name = "instance_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID instanceId;

    @Column(name = "uploaded_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID uploadedBy;

    @Column(name = "storage_key", nullable = false, length = 100)
    private String storageKey;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "public_id", length = 255)
    private String publicId;

    @Column(name = "resource_type", length = 20)
    private String resourceType;

    @Column(length = 20)
    private String format;

    @Column(name = "storage_version")
    private Long version;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();

    protected ApprovalAttachment() {}

    public ApprovalAttachment(
            UUID instanceId, UUID uploadedBy, String storageKey, String originalName,
            String contentType, long fileSize, String publicId, String resourceType,
            String format, long version) {
        this.instanceId = instanceId;
        this.uploadedBy = uploadedBy;
        this.storageKey = storageKey;
        this.originalName = originalName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.publicId = publicId;
        this.resourceType = resourceType;
        this.format = format;
        this.version = version;
    }

    public UUID getInstanceId() { return instanceId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalName() { return originalName; }
    public String getContentType() { return contentType; }
    public long getFileSize() { return fileSize; }
    public String getPublicId() { return publicId; }
    public String getResourceType() { return resourceType; }
    public String getFormat() { return format; }
    public Long getVersion() { return version; }
    public Instant getUploadedAt() { return uploadedAt; }
}
