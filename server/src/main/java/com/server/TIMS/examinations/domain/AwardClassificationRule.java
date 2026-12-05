package com.server.TIMS.examinations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "award_classification_rules", uniqueConstraints = @UniqueConstraint(
    name = "uq_award_classification_rule",
    columnNames = {"institution_id", "programme_id", "classification"}))
public class AwardClassificationRule extends InstitutionScopedEntity {
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "classification", nullable = false, length = 80)
    private String classification;

    @Column(name = "minimum_cgpa", nullable = false, precision = 10, scale = 3)
    private BigDecimal minimumCgpa;

    @Column(name = "maximum_cgpa", precision = 10, scale = 3)
    private BigDecimal maximumCgpa;

    protected AwardClassificationRule() {}

    public AwardClassificationRule(UUID programmeId, String classification,
                                   BigDecimal minimumCgpa, BigDecimal maximumCgpa) {
        this.programmeId = programmeId;
        this.classification = classification;
        this.minimumCgpa = minimumCgpa;
        this.maximumCgpa = maximumCgpa;
    }

    public UUID getProgrammeId() { return programmeId; }
    public String getClassification() { return classification; }
    public BigDecimal getMinimumCgpa() { return minimumCgpa; }
    public BigDecimal getMaximumCgpa() { return maximumCgpa; }
}
