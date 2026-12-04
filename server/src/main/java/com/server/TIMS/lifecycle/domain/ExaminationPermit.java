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
@Table(name = "examination_permits")
public class ExaminationPermit extends InstitutionScopedEntity {
    @Column(name = "session_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sessionId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "permit_number", nullable = false, length = 60)
    private String permitNumber;

    @Column(name = "verification_code", nullable = false, length = 80)
    private String verificationCode;

    @Column(name = "eligibility_status", nullable = false, length = 40)
    private String eligibilityStatus;

    @Column(name = "academic_status", nullable = false, length = 40)
    private String academicStatus;

    @Column(name = "financial_status", nullable = false, length = 40)
    private String financialStatus;

    @Column(name = "course_codes_csv", length = 1000)
    private String courseCodesCsv;

    @Column(length = 500)
    private String reason;

    @Column(name = "revoked_reason", length = 500)
    private String revokedReason;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "issued_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID issuedBy;

    protected ExaminationPermit() {}

    public ExaminationPermit(UUID sessionId, UUID studentId, UUID academicPeriodId,
                             String permitNumber, String verificationCode, String eligibilityStatus,
                             String academicStatus, String financialStatus, String courseCodesCsv,
                             String reason, UUID issuedBy) {
        this.sessionId = sessionId;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.permitNumber = permitNumber;
        this.verificationCode = verificationCode;
        this.eligibilityStatus = eligibilityStatus;
        this.academicStatus = academicStatus;
        this.financialStatus = financialStatus;
        this.courseCodesCsv = courseCodesCsv;
        this.reason = reason;
        this.issuedBy = issuedBy;
        this.issuedAt = "PERMIT_GENERATED".equals(eligibilityStatus) || "PROVISIONALLY_ELIGIBLE".equals(eligibilityStatus)
            ? Instant.now() : null;
    }

    public UUID getSessionId() { return sessionId; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getPermitNumber() { return permitNumber; }
    public String getVerificationCode() { return verificationCode; }
    public String getEligibilityStatus() { return eligibilityStatus; }
    public String getAcademicStatus() { return academicStatus; }
    public String getFinancialStatus() { return financialStatus; }
    public String getCourseCodesCsv() { return courseCodesCsv; }
    public String getReason() { return reason; }
    public String getRevokedReason() { return revokedReason; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public UUID getIssuedBy() { return issuedBy; }

    public void revoke(String reason) {
        this.eligibilityStatus = "PERMIT_REVOKED";
        this.revokedReason = reason;
        this.revokedAt = Instant.now();
    }
}
