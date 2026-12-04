package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "institution_clearance_policies")
public class InstitutionClearancePolicy extends InstitutionScopedEntity {
    @Column(name = "activity_type", nullable = false, length = 30)
    private String activityType;

    @Column(name = "min_payment_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal minPaymentPercent = new BigDecimal("100.00");

    @Column(name = "allow_approved_payment_plan", nullable = false)
    private boolean allowApprovedPaymentPlan = true;

    @Column(name = "require_no_financial_hold", nullable = false)
    private boolean requireNoFinancialHold = true;

    @Column(name = "min_attendance_percent", precision = 5, scale = 2)
    private BigDecimal minAttendancePercent;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected InstitutionClearancePolicy() {}

    public InstitutionClearancePolicy(String activityType, BigDecimal minPaymentPercent,
                                      boolean allowApprovedPaymentPlan, boolean requireNoFinancialHold,
                                      BigDecimal minAttendancePercent) {
        this.activityType = activityType;
        this.minPaymentPercent = minPaymentPercent;
        this.allowApprovedPaymentPlan = allowApprovedPaymentPlan;
        this.requireNoFinancialHold = requireNoFinancialHold;
        this.minAttendancePercent = minAttendancePercent;
    }

    public String getActivityType() { return activityType; }
    public BigDecimal getMinPaymentPercent() { return minPaymentPercent; }
    public boolean isAllowApprovedPaymentPlan() { return allowApprovedPaymentPlan; }
    public boolean isRequireNoFinancialHold() { return requireNoFinancialHold; }
    public BigDecimal getMinAttendancePercent() { return minAttendancePercent; }
    public boolean isActive() { return active; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(BigDecimal minPaymentPercent, boolean allowApprovedPaymentPlan,
                       boolean requireNoFinancialHold, BigDecimal minAttendancePercent, boolean active) {
        this.minPaymentPercent = minPaymentPercent;
        this.allowApprovedPaymentPlan = allowApprovedPaymentPlan;
        this.requireNoFinancialHold = requireNoFinancialHold;
        this.minAttendancePercent = minAttendancePercent;
        this.active = active;
        this.updatedAt = Instant.now();
    }
}
