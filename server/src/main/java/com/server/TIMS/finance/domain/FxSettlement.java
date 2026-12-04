package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fx_settlements", uniqueConstraints = {
    @UniqueConstraint(name = "uq_fx_settlement_idempotency", columnNames = {"institution_id", "idempotency_key"})
})
public class FxSettlement extends InstitutionScopedEntity {
    @Column(name = "invoice_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID invoiceId;

    @Column(name = "payment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID paymentId;

    @Column(name = "source_currency", nullable = false, length = 3)
    private String sourceCurrency;

    @Column(name = "source_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal sourceAmount;

    @Column(name = "target_currency", nullable = false, length = 3)
    private String targetCurrency;

    @Column(name = "target_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal targetAmount;

    @Column(name = "conversion_rate", nullable = false, precision = 20, scale = 10)
    private BigDecimal conversionRate;

    @Column(name = "realized_gain_loss_ugx", nullable = false, precision = 19, scale = 4)
    private BigDecimal realizedGainLossUgx;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FxSettlement() {}

    public FxSettlement(UUID invoiceId, UUID paymentId, String sourceCurrency, BigDecimal sourceAmount,
                        String targetCurrency, BigDecimal targetAmount, BigDecimal conversionRate,
                        BigDecimal realizedGainLossUgx, String idempotencyKey) {
        this.invoiceId = invoiceId;
        this.paymentId = paymentId;
        this.sourceCurrency = sourceCurrency;
        this.sourceAmount = sourceAmount;
        this.targetCurrency = targetCurrency;
        this.targetAmount = targetAmount;
        this.conversionRate = conversionRate;
        this.realizedGainLossUgx = realizedGainLossUgx;
        this.idempotencyKey = idempotencyKey;
    }

    public UUID getInvoiceId() { return invoiceId; }
    public UUID getPaymentId() { return paymentId; }
    public String getSourceCurrency() { return sourceCurrency; }
    public BigDecimal getSourceAmount() { return sourceAmount; }
    public String getTargetCurrency() { return targetCurrency; }
    public BigDecimal getTargetAmount() { return targetAmount; }
    public BigDecimal getConversionRate() { return conversionRate; }
    public BigDecimal getRealizedGainLossUgx() { return realizedGainLossUgx; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
