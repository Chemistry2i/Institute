package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "fx_rates")
public class FxRate extends InstitutionScopedEntity {
    @Column(name = "base_currency", nullable = false, length = 12)
    private String baseCurrency;
    @Column(name = "quote_currency", nullable = false, length = 12)
    private String quoteCurrency;
    @Column(nullable = false, precision = 14, scale = 6)
    private BigDecimal rate;
    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FxRate() {}

    public FxRate(String baseCurrency, String quoteCurrency, BigDecimal rate, LocalDate effectiveDate) {
        this.baseCurrency = baseCurrency;
        this.quoteCurrency = quoteCurrency;
        this.rate = rate;
        this.effectiveDate = effectiveDate;
    }

    public String getBaseCurrency() { return baseCurrency; }
    public String getQuoteCurrency() { return quoteCurrency; }
    public BigDecimal getRate() { return rate; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateRate(BigDecimal rate) {
        this.rate = rate;
    }
}
