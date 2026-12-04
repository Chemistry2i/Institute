package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;
@Entity @Table(name="reconciliation_items",uniqueConstraints=@UniqueConstraint(name="uq_reconciliation_external_reference",columnNames={"institution_id","external_reference"}))
public class ReconciliationItem extends InstitutionScopedEntity {
 @Column(name="batch_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID batchId;
 @Column(name="external_reference",nullable=false,length=100) private String externalReference;
 @Column(name="student_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
 @Column(name="invoice_number",length=40) private String invoiceNumber;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ReconciliationItemStatus status;
 @Column(name="payment_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID paymentId;
 @Column(length=240) private String message;
 protected ReconciliationItem(){}
 public ReconciliationItem(UUID batchId,String reference,UUID studentId,String invoiceNumber,BigDecimal amount,ReconciliationItemStatus status,UUID paymentId,String message){this.batchId=batchId;this.externalReference=reference;this.studentId=studentId;this.invoiceNumber=invoiceNumber;this.amount=amount;this.status=status;this.paymentId=paymentId;this.message=message;}
 public UUID getBatchId(){return batchId;} public String getExternalReference(){return externalReference;} public UUID getStudentId(){return studentId;} public String getInvoiceNumber(){return invoiceNumber;}
 public BigDecimal getAmount(){return amount;} public ReconciliationItemStatus getStatus(){return status;} public UUID getPaymentId(){return paymentId;} public String getMessage(){return message;}
 public void match(UUID studentId,String invoiceNumber,UUID paymentId,String message){this.studentId=studentId;this.invoiceNumber=invoiceNumber;this.paymentId=paymentId;this.status=ReconciliationItemStatus.MATCHED;this.message=message;}
}
