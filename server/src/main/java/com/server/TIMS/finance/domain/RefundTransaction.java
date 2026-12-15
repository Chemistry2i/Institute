package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Persisted payout transaction for a {@link RefundRequest} (table created in V88).
 * One row is written whenever an approved refund is paid out.
 */
@Entity
@Table(name = "refund_transactions")
public class RefundTransaction extends InstitutionScopedEntity {

    @Column(name = "refund_request_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID refundRequestId;

    @Column(name = "transaction_reference", nullable = false, length = 100)
    private String transactionReference;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected RefundTransaction() {}

    public RefundTransaction(UUID refundRequestId, String transactionReference, BigDecimal amount,
                             String status, LocalDateTime processedAt) {
        this.refundRequestId = refundRequestId;
        this.transactionReference = transactionReference;
        this.amount = amount;
        this.status = status;
        this.processedAt = processedAt;
    }

    public UUID getRefundRequestId() { return refundRequestId; }
    public String getTransactionReference() { return transactionReference; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
