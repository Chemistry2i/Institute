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
@Table(name = "generated_documents")
public class GeneratedDocument extends InstitutionScopedEntity {
    @Column(name = "document_type", nullable = false, length = 60)
    private String documentType;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "template_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "reference_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID referenceId;

    @Column(name = "reference_type", length = 60)
    private String referenceType;

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ISSUED";

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "revoked_reason", length = 500)
    private String revokedReason;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID revokedBy;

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

    protected GeneratedDocument() {}

    public GeneratedDocument(String documentType, UUID studentId, UUID templateId,
                             String documentNumber, String verificationCode,
                             UUID academicPeriodId, UUID referenceId, String referenceType,
                             UUID issuedBy) {
        this.documentType = documentType;
        this.studentId = studentId;
        this.templateId = templateId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.academicPeriodId = academicPeriodId;
        this.referenceId = referenceId;
        this.referenceType = referenceType;
        this.issuedBy = issuedBy;
    }

    public String getDocumentType() { return documentType; }
    public UUID getStudentId() { return studentId; }
    public UUID getTemplateId() { return templateId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getReferenceId() { return referenceId; }
    public String getReferenceType() { return referenceType; }
    public UUID getIssuedBy() { return issuedBy; }
    public Instant getIssuedAt() { return issuedAt; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getRevokedAt() { return revokedAt; }
    public UUID getRevokedBy() { return revokedBy; }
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

    public void revoke(UUID actorId, String reason) {
        this.status = "REVOKED";
        this.revokedReason = reason;
        this.revokedAt = Instant.now();
        this.revokedBy = actorId;
    }

    public void reissue(UUID actorId) {
        this.versionNumber++;
        this.status = "REISSUED";
        this.revokedReason = null;
        this.revokedAt = null;
        this.revokedBy = null;
        this.issuedBy = actorId;
        this.issuedAt = Instant.now();
    }
}