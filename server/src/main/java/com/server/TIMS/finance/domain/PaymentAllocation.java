package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="payment_allocations")
public class PaymentAllocation extends InstitutionScopedEntity {
 @Column(name="payment_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID paymentId;
 @Column(name="invoice_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID invoiceId;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
 @Column(name="allocated_at",nullable=false) private LocalDateTime allocatedAt=LocalDateTime.now();
 protected PaymentAllocation(){}
 public PaymentAllocation(UUID paymentId,UUID invoiceId,BigDecimal amount){this.paymentId=paymentId;this.invoiceId=invoiceId;this.amount=amount;}
 public UUID getPaymentId(){return paymentId;} public UUID getInvoiceId(){return invoiceId;} public BigDecimal getAmount(){return amount;} public LocalDateTime getAllocatedAt(){return allocatedAt;}
}
