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

    @Column(name = "payment_receipt_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID paymentReceiptId;

    @Column(name = "reminder_7_sent_at")
    private Instant reminder7SentAt;

    @Column(name = "reminder_1_sent_at")
    private Instant reminder1SentAt;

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
    public UUID getPaymentReceiptId() { return paymentReceiptId; }
    public Instant getReminder7SentAt() { return reminder7SentAt; }
    public Instant getReminder1SentAt() { return reminder1SentAt; }

    public void markPaid(BigDecimal paidAmount, UUID paymentReceiptId) {
        if ("PAID".equals(status) || this.paymentReceiptId != null) {
            throw new IllegalStateException("Instalment is already settled");
        }
        if (paidAmount == null || paidAmount.compareTo(amount) != 0) {
            throw new IllegalArgumentException("The recorded payment must match the instalment amount");
        }
        if (paymentReceiptId == null) {
            throw new IllegalArgumentException("A payment receipt is required to settle an instalment");
        }
        this.paidAmount = paidAmount;
        this.paymentReceiptId = paymentReceiptId;
        this.status = "PAID";
        this.paidAt = Instant.now();
    }

    public void reversePayment() {
        if (paymentReceiptId == null) {
            throw new IllegalStateException("Instalment has no linked payment receipt");
        }
        paidAmount = BigDecimal.ZERO;
        paymentReceiptId = null;
        paidAt = null;
        status = dueOn.isBefore(LocalDate.now()) ? "OVERDUE" : "PENDING";
    }

    public void markOverdue() {
        if ("PENDING".equals(status)) status = "OVERDUE";
    }

    public boolean markReminderSent(int daysBeforeDue) {
        if (daysBeforeDue == 7) {
            if (reminder7SentAt != null) return false;
            reminder7SentAt = Instant.now();
            return true;
        }
        if (daysBeforeDue == 1) {
            if (reminder1SentAt != null) return false;
            reminder1SentAt = Instant.now();
            return true;
        }
        throw new IllegalArgumentException("Only seven-day and one-day reminders are supported");
    }
}
