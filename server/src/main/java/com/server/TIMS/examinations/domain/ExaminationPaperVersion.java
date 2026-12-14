package com.server.TIMS.examinations.domain;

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
@Table(name = "examination_paper_versions")
public class ExaminationPaperVersion extends InstitutionScopedEntity {
    @Column(name = "examination_paper_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPaperId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "file_reference", length = 500)
    private String fileReference;

    @Column(name = "storage_key", length = 255)
    private String storageKey;

    @Column(name = "sha256_hash", length = 64)
    private String sha256Hash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaperVersionStatus status = PaperVersionStatus.DRAFT;

    @Column(name = "prepared_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID preparedBy;

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationPaperVersion() {}

    public ExaminationPaperVersion(UUID examinationPaperId, int versionNumber,
                                   String fileReference, String storageKey, UUID preparedBy) {
        this.examinationPaperId = examinationPaperId;
        this.versionNumber = versionNumber;
        this.fileReference = fileReference;
        this.storageKey = storageKey;
        this.preparedBy = preparedBy;
    }

    public UUID getExaminationPaperId() { return examinationPaperId; }
    public int getVersionNumber() { return versionNumber; }
    public String getFileReference() { return fileReference; }
    public String getStorageKey() { return storageKey; }
    public String getSha256Hash() { return sha256Hash; }
    public PaperVersionStatus getStatus() { return status; }
    public UUID getPreparedBy() { return preparedBy; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void approve(UUID actorId, String sha256Hash) {
        if (status != PaperVersionStatus.DRAFT && status != PaperVersionStatus.PENDING_APPROVAL) {
            throw new IllegalArgumentException("Only draft or pending approval versions can be approved");
        }
        this.status = PaperVersionStatus.APPROVED;
        this.approvedBy = actorId;
        if (sha256Hash != null) this.sha256Hash = sha256Hash;
    }

    public void submitForApproval() {
        if (status != PaperVersionStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft versions can be submitted for approval");
        }
        this.status = PaperVersionStatus.PENDING_APPROVAL;
    }

    public void reject() {
        if (status != PaperVersionStatus.PENDING_APPROVAL) {
            throw new IllegalArgumentException("Only pending approval versions can be rejected");
        }
        this.status = PaperVersionStatus.REJECTED;
    }
}
