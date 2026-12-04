package com.server.TIMS.lifecycle.domain;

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
@Table(name = "student_payment_plans")
public class StudentPaymentPlan extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "agreed_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal agreedAmount;

    @Column(nullable = false, length = 3)
    private String currency = "UGX";

    @Column(name = "instalments_count", nullable = false)
    private int instalmentsCount = 2;

    @Column(name = "next_due_on", nullable = false)
    private LocalDate nextDueOn;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentPaymentPlan() {}

    public StudentPaymentPlan(UUID studentId, UUID academicPeriodId, BigDecimal agreedAmount,
                              String currency, int instalmentsCount, LocalDate nextDueOn,
                              UUID approvedBy, String notes) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.agreedAmount = agreedAmount;
        this.currency = currency;
        this.instalmentsCount = instalmentsCount;
        this.nextDueOn = nextDueOn;
        this.approvedBy = approvedBy;
        this.notes = notes;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getAgreedAmount() { return agreedAmount; }
    public String getCurrency() { return currency; }
    public int getInstalmentsCount() { return instalmentsCount; }
    public LocalDate getNextDueOn() { return nextDueOn; }
    public String getStatus() { return status; }
    public UUID getApprovedBy() { return approvedBy; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateStatus(String status) { this.status = status; }
}
