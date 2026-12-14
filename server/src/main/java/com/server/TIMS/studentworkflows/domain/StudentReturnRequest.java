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
@Table(name = "student_return_requests")
public class StudentReturnRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "deferment_request_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID defermentRequestId;

    @Column(name = "intended_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID expectedReturnPeriodId;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentReturnRequest() {}

    public StudentReturnRequest(UUID studentId, UUID defermentRequestId, UUID expectedReturnPeriodId, String reason) {
        this.studentId = studentId;
        this.defermentRequestId = defermentRequestId;
        this.expectedReturnPeriodId = expectedReturnPeriodId;
        this.reason = reason;
    }

    public void decide(String status, UUID actorId) {
        this.status = status;
        this.decidedBy = actorId;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getDefermentRequestId() { return defermentRequestId; }
    public UUID getExpectedReturnPeriodId() { return expectedReturnPeriodId; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
