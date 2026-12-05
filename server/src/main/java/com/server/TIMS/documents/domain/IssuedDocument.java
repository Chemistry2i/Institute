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

    @Column(name = "signed_payload", columnDefinition = "TEXT")
    private String signedPayload;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "template_name_snapshot", length = 120)
    private String templateNameSnapshot;

    @Column(name = "document_title_snapshot", length = 160)
    private String documentTitleSnapshot;

    @Column(name = "institution_name_snapshot", length = 180)
    private String institutionNameSnapshot;

    @Column(name = "template_version_snapshot")
    private Integer templateVersionSnapshot;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID revokedBy;

    @Column(name = "revocation_reason", length = 1000)
    private String revocationReason;

    @Column(name = "reissued_from_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reissuedFromId;

    @Column(name = "reissued_document_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reissuedDocumentId;

    protected IssuedDocument() {
    }

    public IssuedDocument(String reference, UUID templateId, UUID studentId, String studentNumber,
                          String studentName, UUID issuedBy, DocumentTemplate template,
                          UUID reissuedFromId) {
        this.reference = reference;
        this.templateId = templateId;
        this.studentId = studentId;
        this.studentNumber = studentNumber;
        this.studentName = studentName;
        this.issuedBy = issuedBy;
        this.issuedAt = Instant.now();
        this.templateNameSnapshot = template.getName();
        this.documentTitleSnapshot = template.getDocumentTitle();
        this.institutionNameSnapshot = template.getInstitutionName();
        this.templateVersionSnapshot = template.getVersion();
        this.reissuedFromId = reissuedFromId;
    }
    public IssuedDocument(String reference, UUID templateId, String studentNumber,
                          String studentName, String subjectName, UUID issuedBy,
                          DocumentTemplate template, UUID reissuedFromId) {
        this(reference, templateId, (UUID) null, studentNumber, studentName, issuedBy, template, reissuedFromId);
        this.studentId = null;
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
    public String getSignedPayload() { return signedPayload; }
    public Long getFileSize() { return fileSize; }
    public String getTemplateNameSnapshot() { return templateNameSnapshot; }
    public String getDocumentTitleSnapshot() { return documentTitleSnapshot; }
    public String getInstitutionNameSnapshot() { return institutionNameSnapshot; }
    public Integer getTemplateVersionSnapshot() { return templateVersionSnapshot; }
    public String getStatus() { return status; }
    public Instant getRevokedAt() { return revokedAt; }
    public UUID getRevokedBy() { return revokedBy; }
    public String getRevocationReason() { return revocationReason; }
    public UUID getReissuedFromId() { return reissuedFromId; }
    public UUID getReissuedDocumentId() { return reissuedDocumentId; }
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

    public void attachSignedPayload(String signedPayload) {
        this.signedPayload = signedPayload;
    }

    public void revoke(UUID actorId, String reason, UUID reissuedDocumentId) {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Only active documents can be revoked");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A revocation reason is required");
        this.status = "REVOKED";
        this.revokedAt = Instant.now();
        this.revokedBy = java.util.Objects.requireNonNull(actorId, "actorId");
        this.revocationReason = reason.trim();
        this.reissuedDocumentId = reissuedDocumentId;
    }
}
