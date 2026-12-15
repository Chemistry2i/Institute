package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "staff_disciplinary_evidence")
public class StaffDisciplinaryEvidence extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "file_reference", length = 500)
    private String fileReference;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StaffDisciplinaryEvidence() {}

    public StaffDisciplinaryEvidence(UUID caseId, String title, String description, String fileReference, UUID submittedBy) {
        this.caseId = caseId;
        this.title = title;
        this.description = description;
        this.fileReference = fileReference;
        this.submittedBy = submittedBy;
    }

    public UUID getCaseId() { return caseId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getFileReference() { return fileReference; }
    public UUID getSubmittedBy() { return submittedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
