package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="payment_reversals",uniqueConstraints={
 @UniqueConstraint(name="uq_payment_reversals_payment",columnNames={"institution_id","payment_id"}),
 @UniqueConstraint(name="uq_payment_reversals_idempotency",columnNames={"institution_id","idempotency_key"})})
public class PaymentReversal extends InstitutionScopedEntity {
 @Column(name="payment_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID paymentId;
 @Column(nullable=false,length=500) private String reason;
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
 protected PaymentReversal(){}
 public PaymentReversal(UUID paymentId,String reason,String idempotencyKey){this.paymentId=paymentId;this.reason=reason;this.idempotencyKey=idempotencyKey;}
 public UUID getPaymentId(){return paymentId;} public String getReason(){return reason;} public String getIdempotencyKey(){return idempotencyKey;}
}
