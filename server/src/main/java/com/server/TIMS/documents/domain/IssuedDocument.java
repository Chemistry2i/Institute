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
@Table(name = "issued_documents")
public class IssuedDocument extends InstitutionScopedEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(name = "template_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "student_number", nullable = false, length = 30)
    private String studentNumber;

    @Column(name = "student_name", nullable = false, length = 170)
    private String studentName;

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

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

    protected IssuedDocument() {
    }

    public IssuedDocument(String reference, UUID templateId, UUID studentId, String studentNumber,
                          String studentName, UUID issuedBy) {
        this.reference = reference;
        this.templateId = templateId;
        this.studentId = studentId;
        this.studentNumber = studentNumber;
        this.studentName = studentName;
        this.issuedBy = issuedBy;
        this.issuedAt = Instant.now();
    }

    public String getReference() { return reference; }
    public UUID getTemplateId() { return templateId; }
    public UUID getStudentId() { return studentId; }
    public String getStudentNumber() { return studentNumber; }
    public String getStudentName() { return studentName; }
    public UUID getIssuedBy() { return issuedBy; }
    public Instant getIssuedAt() { return issuedAt; }
    public String getStorageKey() { return storageKey; }
    public String getStorageUrl() { return storageUrl; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryFormat() { return cloudinaryFormat; }
    public Long getCloudinaryVersion() { return cloudinaryVersion; }
    public String getSha256Hash() { return sha256Hash; }
    public Long getFileSize() { return fileSize; }
    public void attachFile(String storageKey, String storageUrl, String cloudinaryPublicId,
                           String cloudinaryResourceType, String cloudinaryFormat, long cloudinaryVersion,
                           String sha256Hash, long fileSize) {
        this.storageKey = storageKey;
        this.storageUrl = storageUrl;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.cloudinaryResourceType = cloudinaryResourceType;
        this.cloudinaryFormat = cloudinaryFormat;
        this.cloudinaryVersion = cloudinaryVersion;
        this.sha256Hash = sha256Hash;
        this.fileSize = fileSize;
    }
}
