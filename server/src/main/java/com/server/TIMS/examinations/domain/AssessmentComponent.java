package com.server.TIMS.examinations.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;
@Entity @Table(name="assessment_components")
public class AssessmentComponent extends InstitutionScopedEntity {
    @Column(name="offering_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID offeringId;
    @Column(nullable=false,length=24) private String code;
    @Column(nullable=false,length=150) private String name;
    @Column(nullable=false,precision=5,scale=3) private BigDecimal weight;
    @Column(name="maximum_score",nullable=false,precision=7,scale=3) private BigDecimal maximumScore;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private AssessmentStatus status=AssessmentStatus.DRAFT;
    protected AssessmentComponent(){}
    public AssessmentComponent(UUID offeringId,String code,String name,BigDecimal weight,BigDecimal maximumScore){this.offeringId=offeringId;this.code=code;this.name=name;this.weight=weight;this.maximumScore=maximumScore;}
    public UUID getOfferingId(){return offeringId;} public String getCode(){return code;} public String getName(){return name;}
    public BigDecimal getWeight(){return weight;} public BigDecimal getMaximumScore(){return maximumScore;} public AssessmentStatus getStatus(){return status;}
    public void submit(){if(status!=AssessmentStatus.DRAFT)throw new IllegalArgumentException("Only draft assessments can be submitted");status=AssessmentStatus.SUBMITTED;}
}
