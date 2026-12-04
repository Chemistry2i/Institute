package com.server.TIMS.finance.domain;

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
@Table(name = "fee_waivers")
public class FeeWaiver extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "fee_category_code", nullable = false, length = 40)
    private String feeCategoryCode;

    @Column(name = "waiver_type", nullable = false, length = 30)
    private String waiverType;

    @Column(name = "waiver_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal waiverAmount;

    @Column(name = "waiver_percent", precision = 5, scale = 2)
    private BigDecimal waiverPercent;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Column(name = "approved_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at", nullable = false)
    private Instant approvedAt = Instant.now();

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    protected FeeWaiver() {}

    public FeeWaiver(UUID studentId, UUID academicPeriodId, String feeCategoryCode,
                     String waiverType, BigDecimal waiverAmount, BigDecimal waiverPercent,
                     String reason, UUID approvedBy) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.feeCategoryCode = feeCategoryCode;
        this.waiverType = waiverType;
        this.waiverAmount = waiverAmount;
        this.waiverPercent = waiverPercent;
        this.reason = reason;
        this.approvedBy = approvedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getFeeCategoryCode() { return feeCategoryCode; }
    public String getWaiverType() { return waiverType; }
    public BigDecimal getWaiverAmount() { return waiverAmount; }
    public BigDecimal getWaiverPercent() { return waiverPercent; }
    public String getReason() { return reason; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public String getStatus() { return status; }

    public void revoke(UUID actorId, String reason) {
        this.status = "REVOKED";
    }
}