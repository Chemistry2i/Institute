package com.server.TIMS.studentworkflows.domain;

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
@Table(name = "results_remark_requests")
public class ResultsRemarkRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "course_result_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID originalResultId;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "fee_amount", precision = 14, scale = 2)
    private BigDecimal feeAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "decision_notes", length = 500)
    private String decisionNote;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResultsRemarkRequest() {}

    public ResultsRemarkRequest(UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                                UUID originalResultId, String reason, BigDecimal feeAmount) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.originalResultId = originalResultId;
        this.reason = reason;
        this.feeAmount = feeAmount == null ? BigDecimal.ZERO : feeAmount;
    }

    public void decide(String status, String decisionNote, UUID actorId) {
        this.status = status;
        this.decisionNote = decisionNote;
        this.decidedBy = actorId;
        this.decidedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getOriginalResultId() { return originalResultId; }
    public String getReason() { return reason; }
    public BigDecimal getFeeAmount() { return feeAmount; }
    public String getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
