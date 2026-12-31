package com.server.TIMS.admissions.api;

import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.UUID;

public final class AdmissionsDtos {
    private AdmissionsDtos() {}

    public record ResultRequest(@NotBlank @Size(max = 100) String subject,
                                @NotBlank @Size(max = 30) String grade,
                                @NotBlank @Size(max = 80) String examinationBody) {}

    public record EducationRecordRequest(
        @NotBlank @Size(max = 10) String level,
        @NotBlank @Size(max = 180) String schoolName,
        @NotBlank @Size(max = 40) String centreNumber,
        @NotBlank @Size(max = 40) String candidateNumber,
        @Positive int completionYear,
        @NotNull @Size(min = 1, max = 30) List<@NotNull @Valid ResultRequest> academicResults
    ) {}

    public record ApplicationSubmissionRequest(
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String middleName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 40) String phone,
        @NotNull LocalDate dateOfBirth,
        @NotBlank @Size(max = 30) String gender,
        @NotBlank @Size(max = 80) String nationality,
        @Size(max = 100) String district,
        @NotBlank @Size(max = 180) String location,
        @NotBlank @Size(max = 80) String kinFirstName,
        @Size(max = 80) String kinMiddleName,
        @NotBlank @Size(max = 80) String kinLastName,
        @NotBlank @Size(max = 40) String kinRelationship,
        @NotBlank @Size(max = 40) String kinPhone,
        @Email @Size(max = 180) String kinEmail,
        @NotBlank @Size(max = 180) String previousInstitution,
        @NotBlank @Size(max = 120) String qualification,
        @Positive int completionYear,
        @NotBlank @Size(max = 80) String intake,
        @NotBlank @Size(max = 30) String studyMode,
        @NotEmpty @Size(max = 6) List<@NotNull UUID> programmeChoices,
        @Size(max = 30) List<@NotNull @Valid ResultRequest> academicResults,
        @Size(max = 80) String nationalId,
        @Size(max = 80) String passportNumber,
        @Size(max = 2) List<@NotNull @Valid EducationRecordRequest> educationRecords,
        Boolean hasDisability,
        @Size(max = 1000) String disabilityDetails,
        @Size(max = 40) String admissionRoute,
        @Size(max = 200) String diplomaInstitution,
        @Size(max = 200) String diplomaTitle,
        @Size(max = 80) String diplomaClassification,
        Integer diplomaCompletionYear,
        @Size(max = 120) String matureExamBody,
        Integer matureExamYear,
        java.math.BigDecimal matureExamScore,
        java.math.BigDecimal maturePassMark,
        @Size(max = 80) String intlCountry,
        @Size(max = 120) String intlQualificationSystem,
        @Size(max = 160) String intlQualificationName,
        @Size(max = 160) String intlAwardingBody,
        Integer intlExaminationYear,
        @Size(max = 200) String degreeUniversity,
        @Size(max = 200) String degreeTitle,
        @Size(max = 160) String degreeField,
        Integer degreeGraduationYear,
        @Size(max = 80) String degreeClassification,
        @Size(max = 120) String specialSchemeCategory,
        @Size(max = 200) String mastersUniversity,
        @Size(max = 200) String mastersDegreeTitle,
        @Size(max = 160) String mastersField,
        Integer mastersGraduationYear,
        @Size(max = 80) String mastersClassification,
        java.math.BigDecimal mastersCgpa,
        @Size(max = 200) String phdPreviousDegree,
        @Size(max = 300) String phdResearchTitle,
        @Size(max = 200) String phdResearchArea,
        @Size(max = 4000) String phdConceptSummary
    ) {
        public ApplicationSubmissionRequest(String firstName, String middleName, String lastName, String email,
                String phone, LocalDate dateOfBirth, String gender, String nationality, String district,
                String location, String kinFirstName, String kinMiddleName, String kinLastName,
                String kinRelationship, String kinPhone, String kinEmail, String previousInstitution,
                String qualification, int completionYear, String intake, String studyMode,
                List<UUID> programmeChoices, List<ResultRequest> academicResults) {
            this(firstName, middleName, lastName, email, phone, dateOfBirth, gender, nationality, district,
                location, kinFirstName, kinMiddleName, kinLastName, kinRelationship, kinPhone, kinEmail,
                previousInstitution, qualification, completionYear, intake, studyMode, programmeChoices,
                academicResults,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null);
        }

        public ApplicationSubmissionRequest(String firstName, String middleName, String lastName, String email,
                String phone, LocalDate dateOfBirth, String gender, String nationality, String district,
                String location, String kinFirstName, String kinMiddleName, String kinLastName,
                String kinRelationship, String kinPhone, String kinEmail, String previousInstitution,
                String qualification, int completionYear, String intake, String studyMode,
                List<UUID> programmeChoices, List<ResultRequest> academicResults, String nationalId,
                String passportNumber, List<EducationRecordRequest> educationRecords) {
            this(firstName, middleName, lastName, email, phone, dateOfBirth, gender, nationality, district,
                location, kinFirstName, kinMiddleName, kinLastName, kinRelationship, kinPhone, kinEmail,
                previousInstitution, qualification, completionYear, intake, studyMode, programmeChoices,
                academicResults, nationalId, passportNumber, educationRecords,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null,
                null, null);
        }
    }

    public record ApplicationCreatedResponse(String reference, String applicantAccessToken) {}
    public record ApplicantCentralRegistrationStatusResponse(String status, String followUpReason) {}
    public record ProgrammeOption(UUID id, String code, String name, String faculty, int durationYears) {}
    public record PublicCampusOption(UUID id, String code, String name, String location) {}
    public record PublicInstitutionProfile(
        String name, String shortName, String code, String email, String phone,
        String address, String location, String currency, String logoDataUrl,
        List<PublicCampusOption> campuses
    ) {}
    public record IntakeOption(UUID id, String name, LocalDate opensOn, LocalDate closesOn) {}
    public record ProgrammeChoiceResponse(UUID id, UUID programmeId, String code, String name, String faculty,
                                          int durationYears, int priority) {}
    public record AcademicResultResponse(String subject, String grade, String examinationBody) {}
    public record EducationRecordResponse(String level, String schoolName, String centreNumber,
                                          String candidateNumber, int completionYear,
                                          List<AcademicResultResponse> academicResults) {}
    public record DocumentResponse(UUID id, String name, AdmissionDocumentStatus status, boolean required,
                                   String fileName, Long fileSize) {}
    public record HistoryResponse(String message, AdmissionStage stage, String actorType, UUID actorUserId, Instant occurredAt) {}
    public record ApplicationResponse(
        UUID id,
        String reference,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        String gender,
        String nationality,
        String district,
        String location,
        String kinFirstName,
        String kinMiddleName,
        String kinLastName,
        String kinRelationship,
        String kinPhone,
        String kinEmail,
        String previousInstitution,
        String qualification,
        int completionYear,
        String intake,
        String studyMode,
        AdmissionStage stage,
        boolean identityVerified,
        boolean feesCleared,
        boolean applicationFeeVerified,
        boolean duplicateFlagged,
        java.math.BigDecimal eligibilityScore,
        String eligibilityStatus,
        String uceStatus,
        String uaceStatus,
        String admissionRoute,
        String diplomaInstitution,
        String diplomaTitle,
        String diplomaClassification,
        Integer diplomaCompletionYear,
        String hecInstitution,
        String hecTitle,
        String hecClassification,
        Integer hecCompletionYear,
        String matureExamBody,
        Integer matureExamYear,
        java.math.BigDecimal matureExamScore,
        java.math.BigDecimal maturePassMark,
        String intlCountry,
        String intlQualificationSystem,
        String intlQualificationName,
        String intlAwardingBody,
        Integer intlExaminationYear,
        String degreeUniversity,
        String degreeTitle,
        String degreeField,
        Integer degreeGraduationYear,
        String degreeClassification,
        String specialSchemeCategory,
        String mastersUniversity,
        String mastersDegreeTitle,
        String mastersField,
        Integer mastersGraduationYear,
        String mastersClassification,
        java.math.BigDecimal mastersCgpa,
        String phdPreviousDegree,
        String phdResearchTitle,
        String phdResearchArea,
        String phdConceptSummary,
        String selectionStatus,
        Integer programmeRank,
        boolean offerConditional,
        String offerConditions,
        UUID personId,
        UUID studentId,
        UUID offeredProgrammeChoiceId,
        LocalDate offerExpiresOn,
        Instant createdAt,
        Instant updatedAt,
        List<ProgrammeChoiceResponse> programmeChoices,
        List<AcademicResultResponse> academicResults,
        List<EducationRecordResponse> educationRecords,
        List<DocumentResponse> documents,
        List<HistoryResponse> history,
        boolean hasDisability,
        String disabilityDetails,
        java.math.BigDecimal applicationFeeAmount,
        String applicationFeeCurrency,
        Instant applicantProfileConfirmedAt
    ) {}

    public record ApplicantCheckoutResponse(String checkoutUrl, String paymentReference,
                                             java.math.BigDecimal amount, String currency,
                                             Instant expiresAt, boolean alreadyPaid) {}

    public record ApplicantPaymentVerificationRequest(
        @NotBlank @Size(max = 80) String paymentReference,
        @NotBlank @Size(max = 30) String transactionId
    ) {}

    public record ApplicantRegistrationProfileRequest(
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String middleName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Size(max = 40) String phone,
        @NotNull LocalDate dateOfBirth,
        @NotBlank @Size(max = 30) String gender,
        @NotBlank @Size(max = 80) String nationality,
        @Size(max = 100) String district,
        @NotBlank @Size(max = 180) String location,
        @NotBlank @Size(max = 80) String kinFirstName,
        @Size(max = 80) String kinMiddleName,
        @NotBlank @Size(max = 80) String kinLastName,
        @NotBlank @Size(max = 40) String kinRelationship,
        @NotBlank @Size(max = 40) String kinPhone,
        @Email @Size(max = 180) String kinEmail,
        @jakarta.validation.constraints.AssertTrue boolean confirm
    ) {}

    public record ReviewRequest(@NotNull AdmissionStage stage, @Size(max = 500) String note) {}
    public record BulkReviewRequest(@NotEmpty @Size(max = 100) List<@NotNull UUID> applicationIds,
                                    @NotNull AdmissionStage stage, @Size(max = 500) String note) {}
    public record BulkReviewResponse(int requestedCount, int updatedCount, int failedCount, List<String> errors) {}
    public record OfferRequest(@NotNull AdmissionStage stage, UUID programmeChoiceId, LocalDate expiresOn,
                               @Size(max = 500) String note, Boolean conditional,
                               @Size(max = 1000) String conditions) {
        public OfferRequest(AdmissionStage stage, UUID programmeChoiceId, LocalDate expiresOn, String note) {
            this(stage, programmeChoiceId, expiresOn, note, false, null);
        }
    }
    public record NoteRequest(@NotBlank @Size(max = 500) String note) {}
    public record OfferResponseRequest(@NotBlank String reference, boolean accepted) {}
    public record DocumentStatusRequest(@NotNull AdmissionDocumentStatus status, @Size(max = 500) String note) {}
    public record ClearanceRequest(boolean identityVerified, boolean feesCleared, @Size(max = 500) String note) {}
    public record IntakeCapacityRequest(@NotNull UUID programmeId, @Positive int seatCapacity) {}
    public record IntakeRequest(@NotBlank @Size(max = 80) String name, @NotNull LocalDate opensOn,
                                @NotNull LocalDate closesOn, boolean active,
                                @jakarta.validation.constraints.DecimalMin("0.00") java.math.BigDecimal applicationFeeAmount,
                                @NotNull UUID academicPeriodId,
                                @NotEmpty @Size(max = 100) List<@Valid IntakeCapacityRequest> programmeCapacities,
                                UUID campusId) {
        public IntakeRequest(String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                             List<IntakeCapacityRequest> programmeCapacities) {
            this(name, opensOn, closesOn, active, null, null, programmeCapacities, null);
        }

        public IntakeRequest(String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                             BigDecimal applicationFeeAmount, List<IntakeCapacityRequest> programmeCapacities) {
            this(name, opensOn, closesOn, active, applicationFeeAmount, null, programmeCapacities, null);
        }

        public IntakeRequest(String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                             BigDecimal applicationFeeAmount, UUID academicPeriodId,
                             List<IntakeCapacityRequest> programmeCapacities) {
            this(name, opensOn, closesOn, active, applicationFeeAmount, academicPeriodId, programmeCapacities, null);
        }
    }
    public record IntakeStatusRequest(boolean active) {}
    public record IntakeCapacityResponse(UUID programmeId, String programmeCode, String programmeName,
                                         int seatCapacity, long applications) {}
    public record IntakeResponse(UUID id, String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                                 BigDecimal applicationFeeAmount,
                                 UUID academicPeriodId,
                                 List<IntakeCapacityResponse> programmeCapacities,
                                 UUID campusId) {}
    public record EligibilityCriteriaRequest(@NotBlank @Size(max = 80) String intake,
        @NotNull UUID programmeId, @jakarta.validation.constraints.DecimalMin("0.00") BigDecimal minimumScore,
        @jakarta.validation.constraints.DecimalMin("0.00") BigDecimal borderlineScore,
        @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(30) int minimumSubjects,
        int minimumUcePasses, int minimumUacePrincipalPasses, boolean sameSittingRequired,
        Set<String> essentialSubjects, Set<String> relevantSubjects, Set<String> desirableSubjects,
        Set<String> subsidiarySubjects, int maxPrincipalSubjects, int maxEssentialSubjects,
        int thirdBestEssentialWeight, Map<String, BigDecimal> olevelGradeWeights,
        Map<String, BigDecimal> subjectWeights, int availablePlaces, String selectionMethod,
        String tieBreaking, Map<String, BigDecimal> schemeAdjustments,
        java.time.LocalDate effectiveFrom, java.time.LocalDate effectiveTo,
        @Size(max = 60) String admissionScheme, Integer minimumMatureAge, Integer matureExamValidityYears,
        @Size(max = 3000) String requirementNotes) {
        public EligibilityCriteriaRequest(String intake, UUID programmeId, BigDecimal minimumScore,
                BigDecimal borderlineScore, int minimumSubjects) {
            this(intake, programmeId, minimumScore, borderlineScore, minimumSubjects, 5, 2, true,
                java.util.Set.of(), java.util.Set.of(), java.util.Set.of(), java.util.Set.of(), 3, 2, 2,
                java.util.Map.of(), null, 0, "MERIT_RANKING", null, java.util.Map.of(), null, null,
                "UACE_DIRECT", 22, 2, null);
        }
    }
    public record EligibilityCriteriaResponse(String intake, UUID programmeId, BigDecimal minimumScore,
        BigDecimal borderlineScore, int minimumSubjects, int minimumUcePasses, int minimumUacePrincipalPasses,
        boolean sameSittingRequired, Set<String> essentialSubjects, Set<String> relevantSubjects,
        Set<String> desirableSubjects, Set<String> subsidiarySubjects, int maxPrincipalSubjects,
        int maxEssentialSubjects, int thirdBestEssentialWeight, Map<String, BigDecimal> olevelGradeWeights,
        Map<String, BigDecimal> subjectWeights, int availablePlaces, String selectionMethod, String tieBreaking,
        Map<String, BigDecimal> schemeAdjustments, java.time.LocalDate effectiveFrom, java.time.LocalDate effectiveTo,
        boolean approved, int version, String admissionScheme, int minimumMatureAge, int matureExamValidityYears,
        UUID id, String workflowStatus, String proposalRole, UUID proposedBy, Instant proposedAt,
        UUID endorsedBy, Instant endorsedAt, UUID reviewedBy, Instant reviewedAt, String reviewNote,
        String requirementNotes) {}
    public record PublicEligibilityCriteriaResponse(UUID programmeId, String programmeName,
        String admissionScheme, int version, BigDecimal minimumScore, BigDecimal borderlineScore,
        int minimumSubjects, int minimumUcePasses, int minimumUacePrincipalPasses,
        boolean sameSittingRequired, Set<String> essentialSubjects, int availablePlaces,
        String selectionMethod, java.time.LocalDate effectiveFrom, java.time.LocalDate effectiveTo,
        int minimumMatureAge, int matureExamValidityYears, String requirementNotes) {}
    public record EligibilityCriteriaDecisionRequest(@NotBlank @Size(max = 20) String action,
        @Size(max = 1000) String note) {}
    public record ApplicationEvaluationResponse(UUID id, UUID programmeChoiceId, String programmeName,
        String admissionScheme, String eligibilityStatus, BigDecimal score, String uceStatus, String uaceStatus,
        boolean essentialsMet, BigDecimal aLevelWeight, BigDecimal oLevelWeight, BigDecimal schemeAdjustment,
        Integer criteriaVersion, String summaryNote, Instant evaluatedAt, Integer programmeRank,
        String selectionStatus) {}
    public record ResearchProposalRequest(@NotBlank @Size(max = 300) String title,
        @Size(max = 200) String researchArea, @Size(max = 4000) String conceptSummary,
        @Size(max = 30) String status) {}
    public record ResearchProposalResponse(UUID id, UUID applicationId, String title, String researchArea,
        String conceptSummary, String status, Instant createdAt) {}
    public record SupervisorProfileResponse(UUID id, UUID staffId, String name, String researchInterests,
        int maxStudents) {}
    public record SupervisorAssignmentRequest(@NotNull UUID supervisorId, @Size(max = 30) String status) {}
    public record SupervisorAssignmentResponse(UUID id, UUID applicationId, UUID supervisorId,
        String supervisorName, String status, Instant createdAt) {}
    public record HigherDegreesReviewRequest(@NotBlank @Size(max = 120) String committee,
        @NotBlank @Size(max = 40) String decision, @Size(max = 2000) String comments) {}
    public record HigherDegreesReviewResponse(UUID id, UUID applicationId, String committee,
        String decision, String comments, Instant createdAt) {}
    public record ApplicationAppealRequest(@NotBlank @Size(max = 2000) String reason, @Size(max = 30) String status) {}
    public record ApplicationAppealResponse(UUID id, UUID applicationId, String reason, String status, Instant createdAt) {}
    public record ApplicationDefermentRequest(@NotBlank @Size(max = 2000) String reason, @Size(max = 30) String status) {}
    public record ApplicationDefermentResponse(UUID id, UUID applicationId, String reason, String status, Instant createdAt) {}
    public record StaffStudyRequest(@NotBlank @Size(max = 60) String staffNumber,
        @NotBlank @Size(max = 120) String jobTitle, @NotBlank @Size(max = 120) String department,
        boolean requestsStudyLeave, boolean requestsFinancialSupport) {}
    public record StaffStudyDecisionRequest(@NotBlank @Size(max = 30) String status, @Size(max = 500) String note) {}
    public record StaffStudyResponse(UUID id, UUID applicationId, String staffNumber, String jobTitle,
        String department, boolean requestsStudyLeave, boolean requestsFinancialSupport, String status, Instant createdAt) {}
    public record FeeVerificationRequest(@NotBlank @Size(max = 100) String paymentReference,
        @NotNull @jakarta.validation.constraints.DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank @Size(min = 3, max = 3) String currency) {}
    public record BatchOfferRequest(@NotBlank String intake, @NotNull UUID programmeId,
        @NotNull LocalDate expiresOn, @jakarta.validation.constraints.Min(1) int maximumOffers) {}
    public record BatchOfferResponse(int offersIssued, int waitlisted, int approvalPending, List<UUID> applicationIds) {}
    public record AdmissionLetterVerificationResponse(boolean authentic, String offerStatus,
        String intake, String programme, LocalDate offerExpiresOn, boolean conditional) {}
    public record OfferConditionRequest(@Size(max = 500) String note) {}
    public record StageCount(AdmissionStage stage, long count) {}
    public record IntakeCount(String intake, long count) {}
    public record SummaryResponse(long totalApplications, List<StageCount> stages, List<IntakeCount> intakes,
                                  long documentsAwaitingVerification, long requiredDocumentsMissing,
                                  long offersAwaitingResponse, long clearancesOutstanding,
                                  long applicationsAwaitingMatriculation) {}
    public record ApplicationUpdateRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String middleName,
        @Size(max = 100) String lastName,
        @Size(max = 200) String email,
        @Size(max = 30) String phone,
        @Size(max = 100) String gender,
        @Size(max = 100) String nationality,
        @Size(max = 100) String district,
        @Size(max = 100) String location,
        @Size(max = 100) String kinFirstName,
        @Size(max = 100) String kinMiddleName,
        @Size(max = 100) String kinLastName,
        @Size(max = 100) String kinRelationship,
        @Size(max = 30) String kinPhone,
        @Size(max = 200) String kinEmail,
        @Size(max = 100) String previousInstitution,
        @Size(max = 100) String qualification,
        @jakarta.validation.constraints.Min(1900) Integer completionYear,
        @Size(max = 80) String intake,
        @Size(max = 50) String studyMode,
        Boolean hasDisability,
        @Size(max = 500) String disabilityDetails) {}
}
