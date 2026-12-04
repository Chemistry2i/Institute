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
@Table(name = "sponsor_consolidated_invoices", uniqueConstraints = {
    @UniqueConstraint(name = "uq_sponsor_invoice_period",
        columnNames = {"institution_id", "sponsorship_id", "academic_period_id"}),
    @UniqueConstraint(name = "uq_sponsor_invoice_number", columnNames = {"institution_id", "invoice_number"})
})
public class SponsorConsolidatedInvoice extends InstitutionScopedEntity {
    @Column(name = "sponsorship_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sponsorshipId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "invoice_number", nullable = false, length = 40)
    private String invoiceNumber;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 20)
    private String status = "POSTED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SponsorConsolidatedInvoice() {}

    public SponsorConsolidatedInvoice(UUID sponsorshipId, UUID academicPeriodId, String invoiceNumber,
                                      String currency, BigDecimal totalAmount) {
        this.sponsorshipId = sponsorshipId;
        this.academicPeriodId = academicPeriodId;
        this.invoiceNumber = invoiceNumber;
        this.currency = currency;
        this.totalAmount = totalAmount;
    }

    public UUID getSponsorshipId() { return sponsorshipId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public String getCurrency() { return currency; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
