package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "institutional_rules")
public class InstitutionalRule extends InstitutionScopedEntity {
    @Column(name = "min_probation_gpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal minProbationGpa = new BigDecimal("2.00");

    @Column(name = "max_consecutive_probations", nullable = false)
    private int maxConsecutiveProbations = 2;

    @Column(name = "max_credits_per_semester", nullable = false)
    private int maxCreditsPerSemester = 24;

    @Column(name = "retake_fee_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal retakeFeeAmount = new BigDecimal("150000.00");
    @Column(name = "late_registration_fee_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal lateRegistrationFeeAmount = new BigDecimal("50000.00");

    @Column(name = "retake_grade_policy", nullable = false, length = 30)
    private String retakeGradePolicy = "REPLACE";

    @Column(name = "deferment_max_semesters", nullable = false)
    private int defermentMaxSemesters = 2;

    @Column(name = "allow_self_profile_update", nullable = false)
    private boolean allowSelfProfileUpdate = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public InstitutionalRule() {}

    public void update(BigDecimal minProbationGpa, int maxConsecutiveProbations, int maxCreditsPerSemester,
                       BigDecimal retakeFeeAmount, BigDecimal lateRegistrationFeeAmount,
                       String retakeGradePolicy, int defermentMaxSemesters,
                       boolean allowSelfProfileUpdate) {
        this.minProbationGpa = minProbationGpa;
        this.maxConsecutiveProbations = maxConsecutiveProbations;
        this.maxCreditsPerSemester = maxCreditsPerSemester;
        this.retakeFeeAmount = retakeFeeAmount;
        this.lateRegistrationFeeAmount = lateRegistrationFeeAmount;
        this.retakeGradePolicy = retakeGradePolicy;
        this.defermentMaxSemesters = defermentMaxSemesters;
        this.allowSelfProfileUpdate = allowSelfProfileUpdate;
        this.updatedAt = Instant.now();
    }

    public BigDecimal getMinProbationGpa() { return minProbationGpa; }
    public int getMaxConsecutiveProbations() { return maxConsecutiveProbations; }
    public int getMaxCreditsPerSemester() { return maxCreditsPerSemester; }
    public BigDecimal getRetakeFeeAmount() { return retakeFeeAmount; }
    public BigDecimal getLateRegistrationFeeAmount() { return lateRegistrationFeeAmount; }
    public String getRetakeGradePolicy() { return retakeGradePolicy; }
    public int getDefermentMaxSemesters() { return defermentMaxSemesters; }
    public boolean isAllowSelfProfileUpdate() { return allowSelfProfileUpdate; }
    public Instant getUpdatedAt() { return updatedAt; }
}
