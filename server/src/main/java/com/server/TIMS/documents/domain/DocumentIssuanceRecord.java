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
@Table(name = "document_issuance_records")
public class DocumentIssuanceRecord extends InstitutionScopedEntity {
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

    @Column(name = "issued_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    @Column(name = "issuing_office", nullable = false, length = 100)
    private String issuingOffice;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "delivery_method", length = 40)
    private String deliveryMethod;

    @Column(name = "notes", length = 1000)
    private String notes;

    protected DocumentIssuanceRecord() {}

    public DocumentIssuanceRecord(UUID documentId, String documentType, String documentNumber,
                                  UUID studentId, UUID issuedBy, String issuingOffice,
                                  String deliveryMethod, String notes) {
        this.documentId = documentId;
        this.documentType = documentType;
        this.documentNumber = documentNumber;
        this.studentId = studentId;
        this.issuedBy = issuedBy;
        this.issuingOffice = issuingOffice;
        this.deliveryMethod = deliveryMethod;
        this.notes = notes;
    }

    public UUID getDocumentId() { return documentId; }
    public String getDocumentType() { return documentType; }
    public String getDocumentNumber() { return documentNumber; }
    public UUID getStudentId() { return studentId; }
    public UUID getIssuedBy() { return issuedBy; }
    public String getIssuingOffice() { return issuingOffice; }
    public Instant getIssuedAt() { return issuedAt; }
    public String getDeliveryMethod() { return deliveryMethod; }
    public String getNotes() { return notes; }
}