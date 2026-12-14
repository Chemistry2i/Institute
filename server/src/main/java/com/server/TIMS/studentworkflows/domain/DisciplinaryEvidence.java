package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "disciplinary_evidence")
public class DisciplinaryEvidence extends InstitutionScopedEntity {
    @Column(name = "disciplinary_case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID disciplinaryCaseId;

    @Column(name = "evidence_type", length = 80)
    private String evidenceType;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "document_url", length = 1000)
    private String documentReference;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID uploadedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DisciplinaryEvidence() {}

    public DisciplinaryEvidence(UUID disciplinaryCaseId, String evidenceType, String description,
                                String documentReference, UUID uploadedBy) {
        this.disciplinaryCaseId = disciplinaryCaseId;
        this.evidenceType = evidenceType;
        this.description = description;
        this.documentReference = documentReference;
        this.uploadedBy = uploadedBy;
    }

    public UUID getDisciplinaryCaseId() { return disciplinaryCaseId; }
    public String getEvidenceType() { return evidenceType; }
    public String getDescription() { return description; }
    public String getDocumentReference() { return documentReference; }
    public UUID getUploadedBy() { return uploadedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
