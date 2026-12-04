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
@Table(name = "sponsor_consolidated_invoice_lines")
public class SponsorConsolidatedInvoiceLine extends InstitutionScopedEntity {
    @Column(name = "consolidated_invoice_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID consolidatedInvoiceId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "source_invoice_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sourceInvoiceId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    protected SponsorConsolidatedInvoiceLine() {}

    public SponsorConsolidatedInvoiceLine(UUID consolidatedInvoiceId, UUID studentId, UUID sourceInvoiceId,
                                          BigDecimal amount) {
        this.consolidatedInvoiceId = consolidatedInvoiceId;
        this.studentId = studentId;
        this.sourceInvoiceId = sourceInvoiceId;
        this.amount = amount;
    }

    public UUID getConsolidatedInvoiceId() { return consolidatedInvoiceId; }
    public UUID getStudentId() { return studentId; }
    public UUID getSourceInvoiceId() { return sourceInvoiceId; }
    public BigDecimal getAmount() { return amount; }
}
