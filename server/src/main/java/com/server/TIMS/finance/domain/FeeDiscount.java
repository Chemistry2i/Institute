package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "fee_discounts")
public class FeeDiscount extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "fee_category_code", nullable = false, length = 40)
    private String feeCategoryCode;

    @Column(name = "discount_type", nullable = false, length = 30)
    private String discountType;

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "discount_percent", precision = 5, scale = 2)
    private BigDecimal discountPercent;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(name = "approved_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at", nullable = false)
    private Instant approvedAt = Instant.now();

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    protected FeeDiscount() {}

    public FeeDiscount(UUID studentId, UUID academicPeriodId, String feeCategoryCode,
                       String discountType, BigDecimal discountAmount, BigDecimal discountPercent,
                       String reason, LocalDate validFrom, LocalDate validTo, UUID approvedBy) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.feeCategoryCode = feeCategoryCode;
        this.discountType = discountType;
        this.discountAmount = discountAmount;
        this.discountPercent = discountPercent;
        this.reason = reason;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.approvedBy = approvedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getFeeCategoryCode() { return feeCategoryCode; }
    public String getDiscountType() { return discountType; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getDiscountPercent() { return discountPercent; }
    public String getReason() { return reason; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public String getStatus() { return status; }

    public void revoke(UUID actorId, String reason) {
        this.status = "REVOKED";
    }
}