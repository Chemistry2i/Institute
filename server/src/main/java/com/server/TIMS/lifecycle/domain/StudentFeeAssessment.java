package com.server.TIMS.lifecycle.domain;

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
@Table(name = "student_fee_assessments")
public class StudentFeeAssessment extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "year_of_study", nullable = false)
    private int yearOfStudy = 1;

    @Column(name = "tuition_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal tuitionAmount = BigDecimal.ZERO;

    @Column(name = "compulsory_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal compulsoryAmount = BigDecimal.ZERO;

    @Column(name = "optional_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal optionalAmount = BigDecimal.ZERO;

    @Column(name = "previous_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal previousBalance = BigDecimal.ZERO;

    @Column(name = "discount_or_scholarship", nullable = false, precision = 14, scale = 2)
    private BigDecimal discountOrScholarship = BigDecimal.ZERO;

    @Column(name = "total_assessed", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAssessed = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "ASSESSED";

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt = Instant.now();

    @Column(name = "assessed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assessedBy;

    protected StudentFeeAssessment() {}

    public StudentFeeAssessment(UUID studentId, UUID academicPeriodId, UUID programmeId, int yearOfStudy,
                                BigDecimal tuitionAmount, BigDecimal compulsoryAmount, BigDecimal optionalAmount,
                                BigDecimal previousBalance, BigDecimal discountOrScholarship,
                                BigDecimal totalAssessed, String currency, UUID assessedBy) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.programmeId = programmeId;
        this.yearOfStudy = yearOfStudy;
        this.tuitionAmount = tuitionAmount;
        this.compulsoryAmount = compulsoryAmount;
        this.optionalAmount = optionalAmount;
        this.previousBalance = previousBalance;
        this.discountOrScholarship = discountOrScholarship;
        this.totalAssessed = totalAssessed;
        this.currency = currency;
        this.assessedBy = assessedBy;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getProgrammeId() { return programmeId; }
    public int getYearOfStudy() { return yearOfStudy; }
    public BigDecimal getTuitionAmount() { return tuitionAmount; }
    public BigDecimal getCompulsoryAmount() { return compulsoryAmount; }
    public BigDecimal getOptionalAmount() { return optionalAmount; }
    public BigDecimal getPreviousBalance() { return previousBalance; }
    public BigDecimal getDiscountOrScholarship() { return discountOrScholarship; }
    public BigDecimal getTotalAssessed() { return totalAssessed; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public Instant getAssessedAt() { return assessedAt; }
    public UUID getAssessedBy() { return assessedBy; }
}
