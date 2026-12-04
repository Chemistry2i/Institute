package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "library_fine_charges")
public class LibraryFineCharge extends InstitutionScopedEntity {
    @Column(name = "loan_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID loanId;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "assessed_on", nullable = false)
    private LocalDate assessedOn;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    protected LibraryFineCharge() {}

    public LibraryFineCharge(UUID loanId, LocalDate dueOn, LocalDate assessedOn,
                             BigDecimal amount, String currency) {
        this.loanId = loanId;
        this.dueOn = dueOn;
        this.assessedOn = assessedOn;
        this.amount = amount;
        this.currency = currency;
    }

    public UUID getLoanId() { return loanId; }
    public LocalDate getDueOn() { return dueOn; }
    public LocalDate getAssessedOn() { return assessedOn; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
}
