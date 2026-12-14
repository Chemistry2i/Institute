package com.server.TIMS.procurement.domain;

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
@Table(name = "supplier_quotations")
public class SupplierQuotation extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "supplier_id", nullable = false, length = 36)
    private UUID supplierId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requisition_id", length = 36)
    private UUID requisitionId;

    @Column(name = "quotation_reference", nullable = false, length = 100)
    private String quotationReference;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "validity_date")
    private LocalDate validityDate;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SupplierQuotation() {}

    public SupplierQuotation(UUID supplierId, UUID requisitionId, String quotationReference,
                             BigDecimal amount, String currency, LocalDate validityDate) {
        this.supplierId = supplierId;
        this.requisitionId = requisitionId;
        this.quotationReference = quotationReference;
        this.amount = amount;
        this.currency = currency;
        this.validityDate = validityDate;
    }

    public void accept() {
        if (!"SUBMITTED".equals(status)) {
            throw new IllegalArgumentException("Only submitted supplier quotations can be accepted");
        }
        this.status = "ACCEPTED";
    }

    public void reject() {
        if (!"SUBMITTED".equals(status)) {
            throw new IllegalArgumentException("Only submitted supplier quotations can be rejected");
        }
        this.status = "REJECTED";
    }

    public UUID getSupplierId() { return supplierId; }
    public UUID getRequisitionId() { return requisitionId; }
    public String getQuotationReference() { return quotationReference; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public LocalDate getValidityDate() { return validityDate; }
    public String getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
