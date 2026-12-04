package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "gl_accounts")
public class GlAccount extends InstitutionScopedEntity {
    @Column(name = "account_code", nullable = false, length = 40)
    private String accountCode;
    @Column(name = "account_name", nullable = false, length = 160)
    private String accountName;
    @Column(name = "account_type", nullable = false, length = 30)
    private String accountType;
    @Column(nullable = false, length = 12)
    private String currency = "UGX";
    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected GlAccount() {}

    public GlAccount(String accountCode, String accountName, String accountType, String currency, BigDecimal balance) {
        this.accountCode = accountCode;
        this.accountName = accountName;
        this.accountType = accountType;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
        this.balance = balance == null ? BigDecimal.ZERO : balance;
    }

    public String getAccountCode() { return accountCode; }
    public String getAccountName() { return accountName; }
    public String getAccountType() { return accountType; }
    public String getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
