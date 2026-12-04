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
@Table(name = "payment_plan_instalments")
public class PaymentPlanInstalment extends InstitutionScopedEntity {
    @Column(name = "payment_plan_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID paymentPlanId;

    @Column(name = "instalment_number", nullable = false)
    private int instalmentNumber;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "paid_at")
    private Instant paidAt;

    protected PaymentPlanInstalment() {}

    public PaymentPlanInstalment(UUID paymentPlanId, int instalmentNumber, LocalDate dueOn, BigDecimal amount) {
        this.paymentPlanId = paymentPlanId;
        this.instalmentNumber = instalmentNumber;
        this.dueOn = dueOn;
        this.amount = amount;
    }

    public UUID getPaymentPlanId() { return paymentPlanId; }
    public int getInstalmentNumber() { return instalmentNumber; }
    public LocalDate getDueOn() { return dueOn; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public String getStatus() { return status; }
    public Instant getPaidAt() { return paidAt; }

    public void markPaid(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
        this.status = "PAID";
        this.paidAt = Instant.now();
    }
}
