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
@Table(name = "student_accounts", uniqueConstraints = @UniqueConstraint(
    name = "uq_student_accounts_student", columnNames = {"institution_id", "student_id"}))
public class StudentAccount extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "account_number", nullable = false, length = 40)
    private String accountNumber;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "UGX";

    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "total_debits", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalDebits = BigDecimal.ZERO;

    @Column(name = "total_credits", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCredits = BigDecimal.ZERO;

    @Column(name = "closing_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal closingBalance = BigDecimal.ZERO;

    @Column(name = "last_transaction_at")
    private Instant lastTransactionAt;

    @Column(nullable = false)
    private boolean active = true;

    protected StudentAccount() {}

    public StudentAccount(UUID studentId, String accountNumber, String currency, BigDecimal openingBalance) {
        this.studentId = studentId;
        this.accountNumber = accountNumber;
        this.currency = currency;
        this.openingBalance = openingBalance;
        this.closingBalance = openingBalance;
    }

    public UUID getStudentId() { return studentId; }
    public String getAccountNumber() { return accountNumber; }
    public String getCurrency() { return currency; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public BigDecimal getTotalDebits() { return totalDebits; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public BigDecimal getClosingBalance() { return closingBalance; }
    public Instant getLastTransactionAt() { return lastTransactionAt; }
    public boolean isActive() { return active; }

    public void applyDebit(BigDecimal amount) {
        this.totalDebits = this.totalDebits.add(amount);
        this.closingBalance = this.closingBalance.add(amount);
        this.lastTransactionAt = Instant.now();
    }

    public void applyCredit(BigDecimal amount) {
        this.totalCredits = this.totalCredits.add(amount);
        this.closingBalance = this.closingBalance.subtract(amount);
        this.lastTransactionAt = Instant.now();
    }

    public void setActive(boolean active) { this.active = active; }
}