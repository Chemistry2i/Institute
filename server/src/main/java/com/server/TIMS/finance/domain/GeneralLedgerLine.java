package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "general_ledger_lines")
public class GeneralLedgerLine extends InstitutionScopedEntity {
    @Column(name = "journal_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID journalId;

    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal debit;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal credit;

    protected GeneralLedgerLine() {}

    public GeneralLedgerLine(UUID journalId, UUID accountId, BigDecimal debit, BigDecimal credit) {
        this.journalId = journalId;
        this.accountId = accountId;
        this.debit = debit;
        this.credit = credit;
    }

    public UUID getJournalId() { return journalId; }
    public UUID getAccountId() { return accountId; }
    public BigDecimal getDebit() { return debit; }
    public BigDecimal getCredit() { return credit; }
}
