package com.server.TIMS.documents.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "results_slips")
public class ResultsSlip extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "examination_session_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationSessionId;

    @Column(name = "document_number", nullable = false, length = 60)
    private String documentNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "semester_gpa", precision = 5, scale = 2)
    private BigDecimal semesterGpa;

    @Column(name = "cumulative_gpa", precision = 5, scale = 2)
    private BigDecimal cumulativeGpa;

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

    protected ResultsSlip() {}

    public ResultsSlip(UUID studentId, UUID examinationSessionId, String documentNumber,
                       String verificationCode, UUID academicPeriodId, UUID programmeId,
                       BigDecimal semesterGpa, BigDecimal cumulativeGpa, UUID issuedBy) {
        this.studentId = studentId;
        this.examinationSessionId = examinationSessionId;
        this.documentNumber = documentNumber;
        this.verificationCode = verificationCode;
        this.academicPeriodId = academicPeriodId;
        this.programmeId = programmeId;
        this.semesterGpa = semesterGpa;
        this.cumulativeGpa = cumulativeGpa;
        this.issuedBy = issuedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getExaminationSessionId() { return examinationSessionId; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerificationCode() { return verificationCode; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getProgrammeId() { return programmeId; }
    public BigDecimal getSemesterGpa() { return semesterGpa; }
    public BigDecimal getCumulativeGpa() { return cumulativeGpa; }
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