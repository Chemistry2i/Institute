package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "proof_of_enrolment_records")
public class ProofOfEnrolmentRecord extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "enrolment_verification_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID enrolmentVerificationId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(nullable = false, length = 30)
    private String status = "ISSUED";

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "revoked_reason", length = 500)
    private String revokedReason;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    protected ProofOfEnrolmentRecord() {}

    public ProofOfEnrolmentRecord(UUID studentId, UUID enrolmentVerificationId, String documentNumber,
                                  String verificationCode, int versionNumber, UUID issuedBy) {
        this.studentId = studentId;
        this.enrolmentVerificationId = enrolmentVerificationId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.versionNumber = versionNumber;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getEnrolmentVerificationId() { return enrolmentVerificationId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getIssuedAt() { return issuedAt; }
    public UUID getIssuedBy() { return issuedBy; }

    public void revoke(String reason) {
        this.status = "REVOKED";
        this.revokedReason = reason;
    }
}
