package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "grade_bands")
public class GradeBand extends InstitutionScopedEntity {
    @Column(name = "grading_scale_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID gradingScaleId;
    @Column(nullable = false, length = 10)
    private String grade;
    @Column(name = "minimum_score", nullable = false, precision = 7, scale = 3)
    private BigDecimal minimumScore;
    @Column(name = "maximum_score", nullable = false, precision = 7, scale = 3)
    private BigDecimal maximumScore;
    @Column(name = "grade_points", precision = 5, scale = 3)
    private BigDecimal gradePoints;
    @Column(name = "pass_grade", nullable = false)
    private boolean passGrade;

    protected GradeBand() {}
    public GradeBand(UUID gradingScaleId, String grade, BigDecimal minimumScore, BigDecimal maximumScore,
                     BigDecimal gradePoints, boolean passGrade) {
        this.gradingScaleId = gradingScaleId;
        this.grade = grade;
        this.minimumScore = minimumScore;
        this.maximumScore = maximumScore;
        this.gradePoints = gradePoints;
        this.passGrade = passGrade;
    }
    public UUID getGradingScaleId() { return gradingScaleId; }
    public String getGrade() { return grade; }
    public BigDecimal getMinimumScore() { return minimumScore; }
    public BigDecimal getMaximumScore() { return maximumScore; }
    public BigDecimal getGradePoints() { return gradePoints; }
    public boolean isPassGrade() { return passGrade; }
}
