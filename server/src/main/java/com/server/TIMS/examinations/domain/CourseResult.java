package com.server.TIMS.examinations.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="course_results")
public class CourseResult extends InstitutionScopedEntity {
    @Column(name="offering_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID offeringId;
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Column(name="grading_scale_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID gradingScaleId;
    @Column(name="total_score",nullable=false,precision=7,scale=3) private BigDecimal totalScore;
    @Column(name="coursework_mark",precision=7,scale=3) private BigDecimal courseworkMark;
    @Column(name="exam_mark",precision=7,scale=3) private BigDecimal examMark;
    @Column(nullable=false,length=10) private String grade;
    @Column(name="grade_points",precision=5,scale=3) private BigDecimal gradePoints;
    @Column(name="pass_status",nullable=false) private boolean passStatus;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ResultStatus status=ResultStatus.DRAFT;
    @Column(name="moderated_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID moderatedBy;
    @Column(name="moderated_at") private LocalDateTime moderatedAt;
    @Column(name="moderation_approved") private Boolean moderationApproved;
    @Column(name="moderation_note",length=500) private String moderationNote;
    @Column(name="approved_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID approvedBy;
    @Column(name="approved_at") private LocalDateTime approvedAt;
    @Column(name="approval_note",length=500) private String approvalNote;
    @Column(name="published_at") private LocalDateTime publishedAt;
    protected CourseResult(){}
    public CourseResult(UUID offeringId,UUID studentId,UUID gradingScaleId,BigDecimal totalScore,String grade,BigDecimal gradePoints,boolean passStatus){
        this.offeringId=offeringId;this.studentId=studentId;this.gradingScaleId=gradingScaleId;this.totalScore=totalScore;this.grade=grade;this.gradePoints=gradePoints;this.passStatus=passStatus;
    }
    public UUID getOfferingId(){return offeringId;} public UUID getStudentId(){return studentId;} public UUID getGradingScaleId(){return gradingScaleId;}
    public BigDecimal getTotalScore(){return totalScore;}
    public BigDecimal getCourseworkMark(){return courseworkMark;}
    public BigDecimal getExamMark(){return examMark;}
    public void setComponentMarks(BigDecimal courseworkMark, BigDecimal examMark){this.courseworkMark=courseworkMark;this.examMark=examMark;} public String getGrade(){return grade;} public BigDecimal getGradePoints(){return gradePoints;}
    public boolean isPassStatus(){return passStatus;} public ResultStatus getStatus(){return status;}
    public UUID getModeratedBy(){return moderatedBy;} public LocalDateTime getModeratedAt(){return moderatedAt;}
    public Boolean getModerationApproved(){return moderationApproved;} public String getModerationNote(){return moderationNote;}
    public UUID getApprovedBy(){return approvedBy;} public LocalDateTime getApprovedAt(){return approvedAt;} public String getApprovalNote(){return approvalNote;}
    public void submit(){
        if(status!=ResultStatus.DRAFT&&status!=ResultStatus.RETURNED)throw new IllegalArgumentException("Only draft or returned results can be submitted");
        status=ResultStatus.SUBMITTED;
    }
    public void hodVerify(UUID reviewer,String note){
        if(status!=ResultStatus.DRAFT&&status!=ResultStatus.SUBMITTED)throw new IllegalArgumentException("Only draft or submitted results can be HOD-verified");
        moderatedBy=reviewer;moderatedAt=LocalDateTime.now();moderationApproved=true;moderationNote=note;
        status=ResultStatus.HOD_VERIFIED;
    }
    public void returnForCorrection(UUID reviewer,String note){
        if(status!=ResultStatus.SUBMITTED&&status!=ResultStatus.HOD_VERIFIED&&status!=ResultStatus.MODERATED&&status!=ResultStatus.DEAN_REVIEWED)
            throw new IllegalArgumentException("Only submitted or under-review results can be returned for correction");
        moderatedBy=reviewer;moderatedAt=LocalDateTime.now();moderationApproved=false;moderationNote=note;
        status=ResultStatus.RETURNED;
    }
    public void deanReview(UUID reviewer,String note){
        if(status!=ResultStatus.HOD_VERIFIED&&status!=ResultStatus.MODERATED)throw new IllegalArgumentException("Only HOD-verified or moderated results can be reviewed by the Dean");
        moderatedBy=reviewer;moderatedAt=LocalDateTime.now();moderationApproved=true;moderationNote=note;
        status=ResultStatus.DEAN_REVIEWED;
    }
    public void moderate(UUID reviewer,String note,boolean approved){
        if(status!=ResultStatus.DRAFT&&status!=ResultStatus.SUBMITTED&&status!=ResultStatus.HOD_VERIFIED)throw new IllegalArgumentException("Only draft, submitted, or HOD-verified results can be moderated");
        moderatedBy=reviewer;moderatedAt=LocalDateTime.now();moderationApproved=approved;moderationNote=note;
        status=approved?ResultStatus.MODERATED:ResultStatus.RETURNED;
    }
    public void approve(UUID reviewer,String note){
        if(status!=ResultStatus.MODERATED&&status!=ResultStatus.HOD_VERIFIED&&status!=ResultStatus.DEAN_REVIEWED)
            throw new IllegalArgumentException("Only moderated, HOD-verified, or Dean-reviewed results can be approved");
        status=ResultStatus.APPROVED;approvedBy=reviewer;approvedAt=LocalDateTime.now();approvalNote=note;
    }
    public void publish(){if(status!=ResultStatus.APPROVED)throw new IllegalArgumentException("Only approved results can be published");status=ResultStatus.PUBLISHED;publishedAt=LocalDateTime.now();}
    public void applyCorrection(BigDecimal total,String grade,BigDecimal points,boolean passed){if(status!=ResultStatus.PUBLISHED)throw new IllegalArgumentException("Correction is only available after publication");this.totalScore=total;this.grade=grade;this.gradePoints=points;this.passStatus=passed;}
}
