package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="refund_requests",uniqueConstraints=@UniqueConstraint(name="uq_refund_requests_idempotency",columnNames={"institution_id","idempotency_key"}))
public class RefundRequest extends InstitutionScopedEntity {
 @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
 @Column(nullable=false,length=3) private String currency;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
 @Column(nullable=false,length=500) private String reason;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private RefundStatus status=RefundStatus.PENDING;
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Column(name="reviewed_at") private LocalDateTime reviewedAt;
 @Column(name="reviewed_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID reviewedBy;
 @Column(name="decision_note",length=500) private String decisionNote;
 @Column(name="payout_reference",length=100) private String payoutReference;
 @Column(name="paid_out_at") private LocalDateTime paidOutAt;
 @Column(name="paid_out_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID paidOutBy;
 protected RefundRequest(){}
 public RefundRequest(UUID studentId,String currency,BigDecimal amount,String reason,String key){this.studentId=studentId;this.currency=currency;this.amount=amount;this.reason=reason;this.idempotencyKey=key;}
 public UUID getStudentId(){return studentId;} public String getCurrency(){return currency;} public BigDecimal getAmount(){return amount;} public String getReason(){return reason;} public RefundStatus getStatus(){return status;} public String getIdempotencyKey(){return idempotencyKey;}
 public UUID getReviewedBy(){return reviewedBy;} public LocalDateTime getReviewedAt(){return reviewedAt;} public String getDecisionNote(){return decisionNote;}
 public String getPayoutReference(){return payoutReference;} public LocalDateTime getPaidOutAt(){return paidOutAt;} public UUID getPaidOutBy(){return paidOutBy;}
 public void approve(UUID reviewer,String note){decide(reviewer,note,RefundStatus.APPROVED);}
 public void reject(UUID reviewer,String note){decide(reviewer,note,RefundStatus.REJECTED);}
 public void recordPayout(UUID actor,String reference){if(status!=RefundStatus.APPROVED)throw new IllegalArgumentException("Only approved refunds can be paid out");status=RefundStatus.PAID_OUT;payoutReference=reference;paidOutAt=LocalDateTime.now();paidOutBy=actor;}
 private void decide(UUID reviewer,String note,RefundStatus outcome){if(status!=RefundStatus.PENDING)throw new IllegalArgumentException("Refund request is not pending");status=outcome;reviewedBy=reviewer;reviewedAt=LocalDateTime.now();decisionNote=note;}
}
