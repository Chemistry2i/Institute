package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "admission_eligibility_criteria", uniqueConstraints = @UniqueConstraint(
    name = "uk_admission_criteria", columnNames = {"institution_id", "intake", "programme_id"}))
public class AdmissionEligibilityCriteria extends InstitutionScopedEntity {
    @Column(nullable = false, length = 80)
    private String intake;
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;
    @Column(name = "minimum_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal minimumScore;
    @Column(name = "borderline_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal borderlineScore;
    @Column(name = "minimum_subjects", nullable = false)
    private int minimumSubjects;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "subject_weights", columnDefinition = "json")
    private Map<String, BigDecimal> subjectWeights;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AdmissionEligibilityCriteria() {}

    public AdmissionEligibilityCriteria(String intake, UUID programmeId, BigDecimal minimumScore,
                                        BigDecimal borderlineScore, int minimumSubjects) {
        this(intake, programmeId, minimumScore, borderlineScore, minimumSubjects, null);
    }

    public AdmissionEligibilityCriteria(String intake, UUID programmeId, BigDecimal minimumScore,
                                        BigDecimal borderlineScore, int minimumSubjects,
                                        Map<String, BigDecimal> subjectWeights) {
        update(minimumScore, borderlineScore, minimumSubjects, subjectWeights);
        this.intake = intake;
        this.programmeId = programmeId;
    }

    public void update(BigDecimal minimumScore, BigDecimal borderlineScore, int minimumSubjects) {
        update(minimumScore, borderlineScore, minimumSubjects, subjectWeights);
    }

    public void update(BigDecimal minimumScore, BigDecimal borderlineScore, int minimumSubjects,
                       Map<String, BigDecimal> subjectWeights) {
        if (minimumScore == null || borderlineScore == null || minimumScore.signum() < 0
            || borderlineScore.signum() < 0 || borderlineScore.compareTo(minimumScore) > 0
            || minimumSubjects < 1 || minimumSubjects > 30) {
            throw new IllegalArgumentException("Eligibility thresholds or minimum subject count are invalid");
        }
        this.minimumScore = minimumScore;
        this.borderlineScore = borderlineScore;
        this.minimumSubjects = minimumSubjects;
        if (subjectWeights != null && subjectWeights.entrySet().stream().anyMatch(entry ->
            entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null
                || entry.getValue().signum() <= 0)) {
            throw new IllegalArgumentException("Subject weights must have a subject and positive weight");
        }
        this.subjectWeights = subjectWeights == null ? Map.of() : subjectWeights.entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                entry -> entry.getKey().trim().toUpperCase(java.util.Locale.ROOT), Map.Entry::getValue));
        this.updatedAt = Instant.now();
    }

    public String getIntake() { return intake; }
    public UUID getProgrammeId() { return programmeId; }
    public BigDecimal getMinimumScore() { return minimumScore; }
    public BigDecimal getBorderlineScore() { return borderlineScore; }
    public int getMinimumSubjects() { return minimumSubjects; }
    public Map<String, BigDecimal> getSubjectWeights() { return subjectWeights == null ? Map.of() : subjectWeights; }
}
