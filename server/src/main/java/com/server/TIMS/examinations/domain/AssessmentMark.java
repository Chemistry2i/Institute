package com.server.TIMS.examinations.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="assessment_marks")
public class AssessmentMark extends InstitutionScopedEntity {
    @Column(name="component_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID componentId;
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Column(nullable=false,precision=7,scale=3) private BigDecimal score;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private MarkStatus status=MarkStatus.DRAFT;
    @Column(name="recorded_by",length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID recordedBy;
    @Column(name="recorded_at",nullable=false) private LocalDateTime recordedAt=LocalDateTime.now();
    @Column(name="submitted_at") private LocalDateTime submittedAt;
    protected AssessmentMark(){}
    public AssessmentMark(UUID componentId,UUID studentId,BigDecimal score,UUID recordedBy){this.componentId=componentId;this.studentId=studentId;this.score=score;this.recordedBy=recordedBy;}
    public UUID getComponentId(){return componentId;} public UUID getStudentId(){return studentId;} public BigDecimal getScore(){return score;} public MarkStatus getStatus(){return status;}
    public void setScore(BigDecimal score){if(status==MarkStatus.SUBMITTED||status==MarkStatus.APPROVED)throw new IllegalArgumentException("Submitted or approved marks require a correction workflow");this.score=score;this.recordedAt=LocalDateTime.now();}
    public void setScore(BigDecimal score,UUID recordedBy){setScore(score);this.recordedBy=recordedBy;}
    public void submit(){if(status!=MarkStatus.DRAFT)throw new IllegalArgumentException("Only draft marks can be submitted");status=MarkStatus.SUBMITTED;submittedAt=LocalDateTime.now();}
}
