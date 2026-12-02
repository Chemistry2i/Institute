package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name="invoice_lines")
public class InvoiceLine extends InstitutionScopedEntity {
    @Column(name="invoice_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID invoiceId;
    @Column(nullable=false,length=180) private String description;
    @Column(nullable=false,precision=10,scale=3) private BigDecimal quantity;
    @Column(name="unit_amount",nullable=false,precision=19,scale=4) private BigDecimal unitAmount;
    @Column(name="line_amount",nullable=false,precision=19,scale=4) private BigDecimal lineAmount;
    protected InvoiceLine(){}
    public InvoiceLine(UUID invoiceId,String description,BigDecimal quantity,BigDecimal unitAmount,BigDecimal lineAmount){this.invoiceId=invoiceId;this.description=description;this.quantity=quantity;this.unitAmount=unitAmount;this.lineAmount=lineAmount;}
    public UUID getInvoiceId(){return invoiceId;} public String getDescription(){return description;} public BigDecimal getQuantity(){return quantity;} public BigDecimal getUnitAmount(){return unitAmount;} public BigDecimal getLineAmount(){return lineAmount;}
}
