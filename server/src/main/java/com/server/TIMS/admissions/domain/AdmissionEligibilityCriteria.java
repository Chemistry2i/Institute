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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "admission_eligibility_criteria", uniqueConstraints = @UniqueConstraint(
    name = "uk_admission_criteria_scheme_ver", columnNames = {"institution_id", "intake", "programme_id", "admission_scheme", "version"}))
public class AdmissionEligibilityCriteria extends InstitutionScopedEntity {
    @Column(nullable = false, length = 80)
    private String intake;
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;
    @Column(name = "admission_scheme", nullable = false, length = 60)
    private String admissionScheme = "UACE_DIRECT";
    @Column(name = "minimum_mature_age", nullable = false)
    private int minimumMatureAge = 22;
    @Column(name = "mature_exam_validity_years", nullable = false)
    private int matureExamValidityYears = 2;
    @Column(name = "minimum_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal minimumScore;
    @Column(name = "borderline_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal borderlineScore;
    @Column(name = "minimum_subjects", nullable = false)
    private int minimumSubjects;
    @Column(name = "minimum_uce_passes", nullable = false)
    private int minimumUcePasses = 5;
    @Column(name = "minimum_uace_principal_passes", nullable = false)
    private int minimumUacePrincipalPasses = 2;
    @Column(name = "same_sitting_required", nullable = false)
    private boolean sameSittingRequired = true;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "essential_subjects", columnDefinition = "json")
    private Set<String> essentialSubjects = new HashSet<>();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "relevant_subjects", columnDefinition = "json")
    private Set<String> relevantSubjects = new HashSet<>();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "desirable_subjects", columnDefinition = "json")
    private Set<String> desirableSubjects = new HashSet<>();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "subsidiary_subjects", columnDefinition = "json")
    private Set<String> subsidiarySubjects = new HashSet<>();
    @Column(name = "max_principal_subjects", nullable = false)
    private int maxPrincipalSubjects = 3;
    @Column(name = "max_essential_subjects", nullable = false)
    private int maxEssentialSubjects = 2;
    @Column(name = "third_best_essential_weight", nullable = false)
    private int thirdBestEssentialWeight = 2;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "olevel_grade_weights", columnDefinition = "json")
    private Map<String, BigDecimal> olevelGradeWeights = new LinkedHashMap<>();
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "subject_weights", columnDefinition = "json")
    private Map<String, BigDecimal> subjectWeights;
    @Column(name = "available_places", nullable = false)
    private int availablePlaces = 0;
    @Column(name = "selection_method", nullable = false, length = 40)
    private String selectionMethod = "MERIT_RANKING";
    @Column(name = "tie_breaking", length = 80)
    private String tieBreaking;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scheme_adjustments", columnDefinition = "json")
    private Map<String, BigDecimal> schemeAdjustments = new LinkedHashMap<>();
    @Column(name = "effective_from")
    private LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
    @Column(name = "approved", nullable = false)
    private boolean approved = false;
    @Column(name = "workflow_status", nullable = false, length = 24)
    private String workflowStatus = "DRAFT";
    @Column(name = "proposal_role", length = 24)
    private String proposalRole;
    @Column(name = "proposed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID proposedBy;
    @Column(name = "proposed_at")
    private Instant proposedAt;
    @Column(name = "endorsed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID endorsedBy;
    @Column(name = "endorsed_at")
    private Instant endorsedAt;
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    @Column(name = "review_note", length = 1000)
    private String reviewNote;
    @Column(name = "requirement_notes", length = 3000)
    private String requirementNotes;
    @Column(name = "version", nullable = false)
    private int version = 1;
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

    public void updateConfig(int minimumUcePasses, int minimumUacePrincipalPasses, boolean sameSittingRequired,
                             Set<String> essentialSubjects, Set<String> relevantSubjects, Set<String> desirableSubjects,
                             Set<String> subsidiarySubjects, int maxPrincipalSubjects, int maxEssentialSubjects,
                             int thirdBestEssentialWeight, Map<String, BigDecimal> olevelGradeWeights,
                             Map<String, BigDecimal> subjectWeights, int availablePlaces, String selectionMethod,
                             String tieBreaking, Map<String, BigDecimal> schemeAdjustments,
                             LocalDate effectiveFrom, LocalDate effectiveTo) {
        if (minimumUcePasses < 1 || minimumUcePasses > 12) {
            throw new IllegalArgumentException("Minimum UCE passes must be between 1 and 12");
        }
        if (minimumUacePrincipalPasses < 1 || minimumUacePrincipalPasses > 5) {
            throw new IllegalArgumentException("Minimum UACE principal passes must be between 1 and 5");
        }
        if (maxPrincipalSubjects < 1 || maxPrincipalSubjects > 6) {
            throw new IllegalArgumentException("Maximum principal subjects must be between 1 and 6");
        }
        if (maxEssentialSubjects < 1 || maxEssentialSubjects > 3) {
            throw new IllegalArgumentException("Maximum essential subjects must be between 1 and 3");
        }
        if (availablePlaces < 0) {
            throw new IllegalArgumentException("Available places cannot be negative");
        }
        String normalizedSelectionMethod = selectionMethod == null || selectionMethod.isBlank()
            ? "MERIT_RANKING" : selectionMethod.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of("MERIT_RANKING", "FIRST_COME").contains(normalizedSelectionMethod)) {
            throw new IllegalArgumentException("Selection method must be MERIT_RANKING or FIRST_COME");
        }
        this.minimumUcePasses = minimumUcePasses;
        this.minimumUacePrincipalPasses = minimumUacePrincipalPasses;
        this.sameSittingRequired = sameSittingRequired;
        this.essentialSubjects = essentialSubjects == null ? new HashSet<>() : new HashSet<>(essentialSubjects);
        this.relevantSubjects = relevantSubjects == null ? new HashSet<>() : new HashSet<>(relevantSubjects);
        this.desirableSubjects = desirableSubjects == null ? new HashSet<>() : new HashSet<>(desirableSubjects);
        this.subsidiarySubjects = subsidiarySubjects == null ? new HashSet<>() : new HashSet<>(subsidiarySubjects);
        this.maxPrincipalSubjects = maxPrincipalSubjects;
        this.maxEssentialSubjects = maxEssentialSubjects;
        this.thirdBestEssentialWeight = thirdBestEssentialWeight;
        this.olevelGradeWeights = olevelGradeWeights == null ? new LinkedHashMap<>() : new LinkedHashMap<>(olevelGradeWeights);
        this.subjectWeights = subjectWeights == null ? Map.of() : subjectWeights.entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                entry -> entry.getKey().trim().toUpperCase(java.util.Locale.ROOT), Map.Entry::getValue));
        this.availablePlaces = availablePlaces;
        this.selectionMethod = normalizedSelectionMethod;
        this.tieBreaking = tieBreaking;
        this.schemeAdjustments = schemeAdjustments == null ? new LinkedHashMap<>() : new LinkedHashMap<>(schemeAdjustments);
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.updatedAt = Instant.now();
    }

    public String getIntake() { return intake; }
    public UUID getProgrammeId() { return programmeId; }
    public String getAdmissionScheme() { return admissionScheme == null ? "UACE_DIRECT" : admissionScheme; }
    public void setAdmissionScheme(String admissionScheme) {
        this.admissionScheme = admissionScheme == null || admissionScheme.isBlank()
            ? "UACE_DIRECT" : admissionScheme.trim().toUpperCase(java.util.Locale.ROOT);
    }
    public int getMinimumMatureAge() { return minimumMatureAge; }
    public void setMinimumMatureAge(int minimumMatureAge) {
        if (minimumMatureAge < 16 || minimumMatureAge > 80) throw new IllegalArgumentException("Minimum mature age must be between 16 and 80");
        this.minimumMatureAge = minimumMatureAge;
    }
    public int getMatureExamValidityYears() { return matureExamValidityYears; }
    public void setMatureExamValidityYears(int matureExamValidityYears) {
        if (matureExamValidityYears < 1 || matureExamValidityYears > 10) throw new IllegalArgumentException("Exam validity years must be between 1 and 10");
        this.matureExamValidityYears = matureExamValidityYears;
    }
    public void setVersion(int version) { this.version = Math.max(1, version); }
    public BigDecimal getMinimumScore() { return minimumScore; }
    public BigDecimal getBorderlineScore() { return borderlineScore; }
    public int getMinimumSubjects() { return minimumSubjects; }
    public int getMinimumUcePasses() { return minimumUcePasses; }
    public int getMinimumUacePrincipalPasses() { return minimumUacePrincipalPasses; }
    public boolean isSameSittingRequired() { return sameSittingRequired; }
    public Set<String> getEssentialSubjects() { return essentialSubjects == null ? Set.of() : essentialSubjects; }
    public Set<String> getRelevantSubjects() { return relevantSubjects == null ? Set.of() : relevantSubjects; }
    public Set<String> getDesirableSubjects() { return desirableSubjects == null ? Set.of() : desirableSubjects; }
    public Set<String> getSubsidiarySubjects() { return subsidiarySubjects == null ? Set.of() : subsidiarySubjects; }
    public int getMaxPrincipalSubjects() { return maxPrincipalSubjects; }
    public int getMaxEssentialSubjects() { return maxEssentialSubjects; }
    public int getThirdBestEssentialWeight() { return thirdBestEssentialWeight; }
    public Map<String, BigDecimal> getOlevelGradeWeights() { return olevelGradeWeights == null ? Map.of() : olevelGradeWeights; }
    public Map<String, BigDecimal> getSubjectWeights() { return subjectWeights == null ? Map.of() : subjectWeights; }
    public int getAvailablePlaces() { return availablePlaces; }
    public String getSelectionMethod() { return selectionMethod; }
    public String getTieBreaking() { return tieBreaking; }
    public Map<String, BigDecimal> getSchemeAdjustments() { return schemeAdjustments == null ? Map.of() : schemeAdjustments; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) {
        this.approved = approved;
        this.workflowStatus = approved ? "APPROVED" : "DRAFT";
    }
    public int getVersion() { return version; }
    public String getWorkflowStatus() { return workflowStatus; }
    public String getProposalRole() { return proposalRole; }
    public UUID getProposedBy() { return proposedBy; }
    public Instant getProposedAt() { return proposedAt; }
    public UUID getEndorsedBy() { return endorsedBy; }
    public Instant getEndorsedAt() { return endorsedAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewNote() { return reviewNote; }
    public String getRequirementNotes() { return requirementNotes; }
    public void setRequirementNotes(String requirementNotes) {
        if (requirementNotes != null && requirementNotes.length() > 3000) {
            throw new IllegalArgumentException("Requirement notes cannot exceed 3000 characters");
        }
        this.requirementNotes = requirementNotes == null || requirementNotes.isBlank()
            ? null : requirementNotes.trim();
    }

    public void startProposal(String proposalRole, UUID proposedBy, int version) {
        this.approved = false;
        this.workflowStatus = "DRAFT";
        this.proposalRole = proposalRole;
        this.proposedBy = proposedBy;
        this.proposedAt = Instant.now();
        this.endorsedBy = null;
        this.endorsedAt = null;
        this.reviewedBy = null;
        this.reviewedAt = null;
        this.reviewNote = null;
        this.version = Math.max(1, version);
    }

    public void submitProposal() {
        this.workflowStatus = "HOD".equals(proposalRole) ? "PENDING_DEAN" : "PENDING_ADMISSIONS";
        this.reviewNote = null;
        this.updatedAt = Instant.now();
    }

    public void decideProposal(String status, UUID reviewerId, String note) {
        this.workflowStatus = status;
        this.approved = "APPROVED".equals(status);
        this.reviewedBy = reviewerId;
        this.reviewedAt = Instant.now();
        this.reviewNote = note;
        this.updatedAt = Instant.now();
    }

    public void endorseProposal(UUID deanId, String note) {
        this.endorsedBy = deanId;
        this.endorsedAt = Instant.now();
        this.workflowStatus = "PENDING_ADMISSIONS";
        this.reviewNote = note;
        this.updatedAt = Instant.now();
    }
}
