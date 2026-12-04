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
@Table(name = "document_reissuance_records")
public class DocumentReissuanceRecord extends InstitutionScopedEntity {
    @Column(name = "original_document_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID originalDocumentId;

    @Column(name = "original_document_type", nullable = false, length = 60)
    private String originalDocumentType;

    @Column(name = "original_document_number", nullable = false, length = 60)
    private String originalDocumentNumber;

    @Column(name = "reissued_document_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reissuedDocumentId;

    @Column(name = "reissued_document_type", nullable = false, length = 60)
    private String reissuedDocumentType;

    @Column(name = "reissued_document_number", nullable = false, length = 60)
    private String reissuedDocumentNumber;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "reissued_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reissuedBy;

    @Column(name = "reissued_at", nullable = false)
    private Instant reissuedAt = Instant.now();

    @Column(name = "reissuance_reason", nullable = false, length = 1000)
    private String reissuanceReason;

    protected DocumentReissuanceRecord() {}

    public DocumentReissuanceRecord(UUID originalDocumentId, String originalDocumentType,
                                    String originalDocumentNumber, UUID reissuedDocumentId,
                                    String reissuedDocumentType, String reissuedDocumentNumber,
                                    UUID studentId, UUID reissuedBy, String reissuanceReason) {
        this.originalDocumentId = originalDocumentId;
        this.originalDocumentType = originalDocumentType;
        this.originalDocumentNumber = originalDocumentNumber;
        this.reissuedDocumentId = reissuedDocumentId;
        this.reissuedDocumentType = reissuedDocumentType;
        this.reissuedDocumentNumber = reissuedDocumentNumber;
        this.studentId = studentId;
        this.reissuedBy = reissuedBy;
        this.reissuanceReason = reissuanceReason;
    }

    public UUID getOriginalDocumentId() { return originalDocumentId; }
    public String getOriginalDocumentType() { return originalDocumentType; }
    public String getOriginalDocumentNumber() { return originalDocumentNumber; }
    public UUID getReissuedDocumentId() { return reissuedDocumentId; }
    public String getReissuedDocumentType() { return reissuedDocumentType; }
    public String getReissuedDocumentNumber() { return reissuedDocumentNumber; }
    public UUID getStudentId() { return studentId; }
    public UUID getReissuedBy() { return reissuedBy; }
    public Instant getReissuedAt() { return reissuedAt; }
    public String getReissuanceReason() { return reissuanceReason; }
}