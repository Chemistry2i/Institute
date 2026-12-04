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
@Table(name = "document_verification_codes")
public class DocumentVerificationCode extends InstitutionScopedEntity {
    @Column(name = "verification_code", nullable = false, unique = true, length = 80)
    private String verificationCode;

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

    @Column(name = "status", nullable = false, length = 20)
    private String status = "VALID";

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DocumentVerificationCode() {}

    public DocumentVerificationCode(String verificationCode, UUID documentId, String documentType,
                                    String documentNumber, UUID studentId, Instant expiresAt) {
        this.verificationCode = verificationCode;
        this.documentId = documentId;
        this.documentType = documentType;
        this.documentNumber = documentNumber;
        this.studentId = studentId;
        this.expiresAt = expiresAt;
    }

    public String getVerificationCode() { return verificationCode; }
    public UUID getDocumentId() { return documentId; }
    public String getDocumentType() { return documentType; }
    public String getDocumentNumber() { return documentNumber; }
    public UUID getStudentId() { return studentId; }
    public String getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void invalidate() { this.status = "INVALID"; }
}