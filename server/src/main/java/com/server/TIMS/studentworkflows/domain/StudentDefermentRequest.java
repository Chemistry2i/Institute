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
@Table(name = "student_deferment_requests")
public class StudentDefermentRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "request_type", nullable = false, length = 30)
    private String requestType;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "expected_return_period", length = 80)
    private String expectedReturnPeriod;

    @Column(nullable = false, length = 800)
    private String reason;

    @Column(nullable = false, length = 40)
    private String status = "SUBMITTED";

    @Column(name = "decision_notes", length = 500)
    private String decisionNotes;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentDefermentRequest() {}

    public StudentDefermentRequest(UUID studentId, String requestType, UUID academicPeriodId,
                                   String expectedReturnPeriod, String reason) {
        this.studentId = studentId;
        this.requestType = requestType;
        this.academicPeriodId = academicPeriodId;
        this.expectedReturnPeriod = expectedReturnPeriod;
        this.reason = reason;
    }

    public void decide(String status, String decisionNotes, UUID actorId) {
        this.status = status;
        this.decisionNotes = decisionNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public String getRequestType() { return requestType; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getExpectedReturnPeriod() { return expectedReturnPeriod; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
