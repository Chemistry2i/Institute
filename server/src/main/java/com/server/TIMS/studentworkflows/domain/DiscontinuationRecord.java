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
@Table(name = "discontinuation_records")
public class DiscontinuationRecord extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(precision = 4, scale = 2)
    private BigDecimal gpa;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "recommended_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recommendedBy;

    @Column(nullable = false, length = 30)
    private String status = "RECOMMENDED";

    @Column(name = "appeal_status", length = 40)
    private String appealStatus;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DiscontinuationRecord() {}

    public DiscontinuationRecord(UUID studentId, UUID academicPeriodId, BigDecimal gpa,
                                 String reason, UUID recommendedBy) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.gpa = gpa;
        this.reason = reason;
        this.recommendedBy = recommendedBy;
    }

    public void decide(String status, String appealStatus, UUID actorId) {
        this.status = status;
        if (appealStatus != null) this.appealStatus = appealStatus;
        this.decidedBy = actorId;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getGpa() { return gpa; }
    public String getReason() { return reason; }
    public UUID getRecommendedBy() { return recommendedBy; }
    public String getStatus() { return status; }
    public String getAppealStatus() { return appealStatus; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
