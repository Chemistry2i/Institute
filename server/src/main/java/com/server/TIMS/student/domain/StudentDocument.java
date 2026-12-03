package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_documents")
public class StudentDocument extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "document_name", nullable = false, length = 100)
    private String name;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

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

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentDocumentStatus status = StudentDocumentStatus.RECEIVED;

    @Column(name = "uploaded_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_note", length = 1000)
    private String reviewNote;

    protected StudentDocument() {
    }

    public StudentDocument(UUID studentId, String name, String fileName, String storageKey,
                           String storageUrl, String cloudinaryPublicId, String cloudinaryResourceType,
                           String cloudinaryFormat, long cloudinaryVersion, String contentType,
                           long fileSize, UUID uploadedBy) {
        this.studentId = studentId;
        this.name = name;
        this.fileName = fileName;
        this.storageKey = storageKey;
        this.storageUrl = storageUrl;
        this.cloudinaryPublicId = cloudinaryPublicId;
        this.cloudinaryResourceType = cloudinaryResourceType;
        this.cloudinaryFormat = cloudinaryFormat;
        this.cloudinaryVersion = cloudinaryVersion;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
    }

    public UUID getStudentId() { return studentId; }
    public String getName() { return name; }
    public String getFileName() { return fileName; }
    public String getStorageKey() { return storageKey; }
    public String getStorageUrl() { return storageUrl; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public String getCloudinaryResourceType() { return cloudinaryResourceType; }
    public String getCloudinaryFormat() { return cloudinaryFormat; }
    public Long getCloudinaryVersion() { return cloudinaryVersion; }
    public String getContentType() { return contentType; }
    public long getFileSize() { return fileSize; }
    public StudentDocumentStatus getStatus() { return status; }
    public UUID getUploadedBy() { return uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewNote() { return reviewNote; }

    public void review(StudentDocumentStatus nextStatus, UUID reviewerId, String note) {
        if (status != StudentDocumentStatus.RECEIVED) {
            throw new IllegalArgumentException("Only received student documents can be reviewed");
        }
        if (nextStatus != StudentDocumentStatus.VERIFIED && nextStatus != StudentDocumentStatus.REJECTED) {
            throw new IllegalArgumentException("A document review must verify or reject the document");
        }
        if (uploadedBy.equals(reviewerId)) {
            throw new IllegalArgumentException("The document uploader cannot review their own upload");
        }
        if (nextStatus == StudentDocumentStatus.REJECTED && (note == null || note.isBlank())) {
            throw new IllegalArgumentException("A reason is required when rejecting a student document");
        }
        status = nextStatus;
        reviewedBy = reviewerId;
        reviewedAt = Instant.now();
        reviewNote = note;
    }
}
