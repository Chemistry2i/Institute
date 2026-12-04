package com.server.TIMS.examinations.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="result_corrections")
public class ResultCorrection extends InstitutionScopedEntity {
    @Column(name="course_result_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID courseResultId;
    @Column(nullable=false,length=500) private String reason;
    @Column(name="previous_total",nullable=false,precision=7,scale=3) private BigDecimal previousTotal;
    @Column(name="new_total",nullable=false,precision=7,scale=3) private BigDecimal newTotal;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private CorrectionStatus status=CorrectionStatus.PENDING;
    @Column(name="reviewed_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID reviewedBy;
    @Column(name="reviewed_at") private LocalDateTime reviewedAt;
    @Column(name="review_note",length=500) private String reviewNote;
    protected ResultCorrection(){}
    public ResultCorrection(UUID courseResultId,String reason,BigDecimal previousTotal,BigDecimal newTotal){this.courseResultId=courseResultId;this.reason=reason;this.previousTotal=previousTotal;this.newTotal=newTotal;}
    public UUID getCourseResultId(){return courseResultId;} public String getReason(){return reason;} public BigDecimal getPreviousTotal(){return previousTotal;} public BigDecimal getNewTotal(){return newTotal;} public CorrectionStatus getStatus(){return status;}
    public UUID getReviewedBy(){return reviewedBy;} public LocalDateTime getReviewedAt(){return reviewedAt;} public String getReviewNote(){return reviewNote;}
    public void approve(UUID reviewer,String note){decide(reviewer,note,CorrectionStatus.APPROVED);}
    public void reject(UUID reviewer,String note){decide(reviewer,note,CorrectionStatus.REJECTED);}
    private void decide(UUID reviewer,String note,CorrectionStatus outcome){
        if(status!=CorrectionStatus.PENDING)throw new IllegalArgumentException("Correction is not pending");
        status=outcome;reviewedBy=reviewer;reviewedAt=LocalDateTime.now();reviewNote=note;
    }
}
