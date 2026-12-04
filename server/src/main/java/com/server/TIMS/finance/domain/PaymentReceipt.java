package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name="payment_receipts",uniqueConstraints={
 @UniqueConstraint(name="uq_payment_receipts_reference",columnNames={"institution_id","payment_reference"}),
 @UniqueConstraint(name="uq_payment_receipts_idempotency",columnNames={"institution_id","idempotency_key"})})
public class PaymentReceipt extends InstitutionScopedEntity {
    @Column(name="payment_reference",nullable=false,length=60) private String paymentReference;
    @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Column(name="payer_account_id",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID payerAccountId;
    @Column(nullable=false,length=3) private String currency;
    @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
    @Column(name="payment_method",nullable=false,length=30) private String paymentMethod;
    @Column(name="received_at",nullable=false) private LocalDateTime receivedAt=LocalDateTime.now();
    @Column(name="reversed", nullable = false)
    private boolean reversed = false;
    protected PaymentReceipt(){}
    public PaymentReceipt(String reference,String key,UUID studentId,String currency,BigDecimal amount,String method){this(reference,key,studentId,currency,amount,method,null);}
    public PaymentReceipt(String reference,String key,UUID studentId,String currency,BigDecimal amount,String method,UUID payerAccountId){this.paymentReference=reference;this.idempotencyKey=key;this.studentId=studentId;this.currency=currency;this.amount=amount;this.paymentMethod=method;this.payerAccountId=payerAccountId;}
    public String getPaymentReference(){return paymentReference;} public String getIdempotencyKey(){return idempotencyKey;} public UUID getStudentId(){return studentId;}
    public UUID getPayerAccountId(){return payerAccountId;}
    public String getCurrency(){return currency;} public BigDecimal getAmount(){return amount;} public String getPaymentMethod(){return paymentMethod;} public LocalDateTime getReceivedAt(){return receivedAt;}
    public boolean isReversed() { return reversed; }
    public void setReversed(boolean reversed) { this.reversed = reversed; }
}
