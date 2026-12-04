package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;
import java.time.LocalDateTime;
@Entity @Table(name="finance_adjustments",uniqueConstraints=@UniqueConstraint(name="uq_finance_adjustments_idempotency",columnNames={"institution_id","idempotency_key"}))
public class FinanceAdjustment extends InstitutionScopedEntity {
 @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
 @Column(nullable=false,length=3) private String currency;
 @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
 @Enumerated(EnumType.STRING) @Column(name="adjustment_type",nullable=false,length=20) private AdjustmentType adjustmentType;
 @Column(nullable=false,length=500) private String reason;
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AdjustmentStatus status=AdjustmentStatus.PENDING;
 @Column(name="reviewed_at") private LocalDateTime reviewedAt;
 @Column(name="reviewed_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID reviewedBy;
 @Column(name="decision_note",length=500) private String decisionNote;
 protected FinanceAdjustment(){}
 public FinanceAdjustment(UUID studentId,String currency,BigDecimal amount,AdjustmentType type,String reason,String key){this.studentId=studentId;this.currency=currency;this.amount=amount;this.adjustmentType=type;this.reason=reason;this.idempotencyKey=key;}
 public UUID getStudentId(){return studentId;} public String getCurrency(){return currency;} public BigDecimal getAmount(){return amount;} public AdjustmentType getAdjustmentType(){return adjustmentType;} public String getReason(){return reason;} public String getIdempotencyKey(){return idempotencyKey;} public AdjustmentStatus getStatus(){return status;}
 public UUID getReviewedBy(){return reviewedBy;} public LocalDateTime getReviewedAt(){return reviewedAt;} public String getDecisionNote(){return decisionNote;}
 public void approve(UUID reviewer,String note){decide(reviewer,note,AdjustmentStatus.APPROVED);}
 public void reject(UUID reviewer,String note){decide(reviewer,note,AdjustmentStatus.REJECTED);}
 private void decide(UUID reviewer,String note,AdjustmentStatus outcome){if(status!=AdjustmentStatus.PENDING)throw new IllegalArgumentException("Adjustment is not pending");status=outcome;reviewedBy=reviewer;reviewedAt=LocalDateTime.now();decisionNote=note;}
}
