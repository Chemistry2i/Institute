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
@Table(name = "document_revocations")
public class DocumentRevocation extends InstitutionScopedEntity {
    @Column(name = "document_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID documentId;

    @Column(name = "document_type", nullable = false, length = 60)
    private String documentType;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "revoked_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID revokedBy;

    @Column(name = "revoked_at", nullable = false)
    private Instant revokedAt = Instant.now();

    @Column(name = "revocation_reason", nullable = false, length = 1000)
    private String revocationReason;

    @Column(name = "replacement_document_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID replacementDocumentId;

    protected DocumentRevocation() {}

    public DocumentRevocation(UUID documentId, String documentType, String documentNumber,
                              UUID studentId, UUID revokedBy, String revocationReason,
                              UUID replacementDocumentId) {
        this.documentId = documentId;
        this.documentType = documentType;
        this.documentNumber = documentNumber;
        this.studentId = studentId;
        this.revokedBy = revokedBy;
        this.revocationReason = revocationReason;
        this.replacementDocumentId = replacementDocumentId;
    }

    public UUID getDocumentId() { return documentId; }
    public String getDocumentType() { return documentType; }
    public String getDocumentNumber() { return documentNumber; }
    public UUID getStudentId() { return studentId; }
    public UUID getRevokedBy() { return revokedBy; }
    public Instant getRevokedAt() { return revokedAt; }
    public String getRevocationReason() { return revocationReason; }
    public UUID getReplacementDocumentId() { return replacementDocumentId; }
}