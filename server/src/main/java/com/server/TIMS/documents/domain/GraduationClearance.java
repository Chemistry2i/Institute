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
@Table(name = "graduation_clearances")
public class GraduationClearance extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "graduation_candidate_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID graduationCandidateId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "clearance_type", nullable = false, length = 40)
    private String clearanceType;

    @Column(name = "financial_clearance", nullable = false)
    private boolean financialClearance = false;

    @Column(name = "academic_clearance", nullable = false)
    private boolean academicClearance = false;

    @Column(name = "library_clearance", nullable = false)
    private boolean libraryClearance = false;

    @Column(name = "other_clearances_csv", length = 500)
    private String otherClearancesCsv;

    @Column(name = "status", nullable = false, length = 20)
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

    protected GraduationClearance() {}

    public GraduationClearance(UUID studentId, UUID graduationCandidateId, String documentNumber,
                               String verificationCode, String clearanceType,
                               boolean financialClearance, boolean academicClearance,
                               boolean libraryClearance, String otherClearancesCsv, UUID issuedBy) {
        this.studentId = studentId;
        this.graduationCandidateId = graduationCandidateId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.clearanceType = clearanceType;
        this.financialClearance = financialClearance;
        this.academicClearance = academicClearance;
        this.libraryClearance = libraryClearance;
        this.otherClearancesCsv = otherClearancesCsv;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getGraduationCandidateId() { return graduationCandidateId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public String getClearanceType() { return clearanceType; }
    public boolean isFinancialClearance() { return financialClearance; }
    public boolean isAcademicClearance() { return academicClearance; }
    public boolean isLibraryClearance() { return libraryClearance; }
    public String getOtherClearancesCsv() { return otherClearancesCsv; }
    public String getStatus() { return status; }
    public int getVersionNumber() { return versionNumber; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getIssuedAt() { return issuedAt; }
    public UUID getIssuedBy() { return issuedBy; }

    public void revoke(UUID actorId, String reason) {
        this.status = "REVOKED";
        this.revokedReason = reason;
    }

    public void reissue(UUID actorId) {
        this.versionNumber++;
        this.status = "REISSUED";
        this.revokedReason = null;
        this.issuedBy = actorId;
        this.issuedAt = Instant.now();
    }
}