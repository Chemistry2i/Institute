package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "application_evaluations")
public class ApplicationEvaluation extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "programme_choice_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeChoiceId;
    @Column(name = "programme_name", nullable = false, length = 200)
    private String programmeName;
    @Column(name = "admission_scheme", nullable = false, length = 60)
    private String admissionScheme = "UACE_DIRECT";
    @Column(name = "eligibility_status", nullable = false, length = 40)
    private String eligibilityStatus;
    @Column(name = "score", precision = 8, scale = 2)
    private BigDecimal score;
    @Column(name = "uce_status", length = 40)
    private String uceStatus;
    @Column(name = "uace_status", length = 40)
    private String uaceStatus;
    @Column(name = "essentials_met", nullable = false)
    private boolean essentialsMet;
    @Column(name = "a_level_weight", precision = 8, scale = 2)
    private BigDecimal aLevelWeight;
    @Column(name = "o_level_weight", precision = 8, scale = 2)
    private BigDecimal oLevelWeight;
    @Column(name = "scheme_adjustment", precision = 8, scale = 2)
    private BigDecimal schemeAdjustment;
    @Column(name = "criteria_version")
    private Integer criteriaVersion;
    @Column(name = "summary_note", length = 500)
    private String summaryNote;
    @Column(name = "programme_rank")
    private Integer programmeRank;
    @Column(name = "selection_status", nullable = false, length = 32)
    private String selectionStatus = "NOT_RANKED";
    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt = Instant.now();

    protected ApplicationEvaluation() {}

    public ApplicationEvaluation(UUID applicationId, UUID programmeChoiceId, String programmeName, String admissionScheme) {
        this.applicationId = applicationId;
        this.programmeChoiceId = programmeChoiceId;
        this.programmeName = programmeName;
        this.admissionScheme = admissionScheme == null || admissionScheme.isBlank() ? "UACE_DIRECT" : admissionScheme;
    }

    public void recordOutcome(String eligibilityStatus, BigDecimal score, String uceStatus, String uaceStatus,
                              boolean essentialsMet, BigDecimal aLevelWeight, BigDecimal oLevelWeight,
                              BigDecimal schemeAdjustment, Integer criteriaVersion, String summaryNote) {
        this.eligibilityStatus = eligibilityStatus;
        this.score = score;
        this.uceStatus = uceStatus;
        this.uaceStatus = uaceStatus;
        this.essentialsMet = essentialsMet;
        this.aLevelWeight = aLevelWeight;
        this.oLevelWeight = oLevelWeight;
        this.schemeAdjustment = schemeAdjustment;
        this.criteriaVersion = criteriaVersion;
        this.summaryNote = summaryNote;
        this.programmeRank = null;
        this.selectionStatus = "NOT_RANKED";
        this.evaluatedAt = Instant.now();
    }

    public void recordSelection(int rank, String selectionStatus) {
        this.programmeRank = rank;
        this.selectionStatus = selectionStatus;
    }

    public UUID getApplicationId() { return applicationId; }
    public UUID getProgrammeChoiceId() { return programmeChoiceId; }
    public String getProgrammeName() { return programmeName; }
    public String getAdmissionScheme() { return admissionScheme; }
    public String getEligibilityStatus() { return eligibilityStatus; }
    public BigDecimal getScore() { return score; }
    public String getUceStatus() { return uceStatus; }
    public String getUaceStatus() { return uaceStatus; }
    public boolean isEssentialsMet() { return essentialsMet; }
    public BigDecimal getALevelWeight() { return aLevelWeight; }
    public BigDecimal getOLevelWeight() { return oLevelWeight; }
    public BigDecimal getSchemeAdjustment() { return schemeAdjustment; }
    public Integer getCriteriaVersion() { return criteriaVersion; }
    public String getSummaryNote() { return summaryNote; }
    public Integer getProgrammeRank() { return programmeRank; }
    public String getSelectionStatus() { return selectionStatus; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
}
