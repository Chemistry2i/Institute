package com.server.TIMS.governance.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class GovernanceDtos {
    private GovernanceDtos() {}

    public record ScopeSummaryResponse(
        UUID accountId,
        boolean unrestricted,
        List<UnitOption> accessibleUnits,
        Set<UUID> accessibleProgrammes,
        List<UnitOption> deanUnits,
        List<UnitOption> hodUnits,
        Set<String> delegatedPermissions
    ) {}

    public record UnitOption(UUID id, String code, String name, String type, UUID parentUnitId) {}

    public record DepartmentComparisonRow(
        UUID departmentId,
        String code,
        String name,
        long staffCount,
        long studentCount,
        long programmeCount,
        long offeringCount,
        long pendingResultsCount,
        double coverageRatePercent,
        long openResourceRequests
    ) {}

    public record WorkloadAlertRow(
        UUID accountId,
        String staffName,
        String employeeNumber,
        String unitName,
        BigDecimal plannedHours,
        long activeOfferings,
        String flag
    ) {}

    public record DeanDashboardResponse(
        UUID selectedUnitId,
        String selectedUnitName,
        long departmentCount,
        long academicStaffCount,
        long studentCount,
        long programmeCount,
        long pendingApprovalsCount,
        long openResourceRequestsCount,
        long expiringAccreditationsCount,
        List<DepartmentComparisonRow> departments,
        List<WorkloadAlertRow> workloadAlerts
    ) {}

    public record HodDashboardResponse(
        UUID selectedUnitId,
        String selectedUnitName,
        long studentCount,
        long lecturerCount,
        long offeringCount,
        long pendingResultVerificationCount,
        long returnedResultCount,
        long openResourceRequestsCount,
        double coverageRatePercent,
        List<WorkloadAlertRow> lecturerWorkloads
    ) {}

    public record ReportingRelationshipRequest(
        @NotNull UUID subordinateAccountId,
        @NotNull UUID supervisorAccountId,
        UUID academicUnitId,
        @NotBlank @Size(max = 40) String relationshipType,
        @NotNull LocalDate startsOn,
        LocalDate endsOn,
        @Size(max = 500) String notes
    ) {}

    public record ReportingRelationshipResponse(
        UUID id, UUID subordinateAccountId, String subordinateName,
        UUID supervisorAccountId, String supervisorName,
        UUID academicUnitId, String unitName, String relationshipType,
        LocalDate startsOn, LocalDate endsOn, boolean active, String notes
    ) {}

    public record AuthorityDelegationRequest(
        @NotNull UUID delegateAccountId,
        UUID academicUnitId,
        @NotBlank @Size(max = 30) String scopeType,
        @NotEmpty List<String> permissions,
        @NotBlank @Size(max = 500) String reason,
        @NotNull LocalDate startsOn,
        @NotNull LocalDate endsOn
    ) {}

    public record AuthorityDelegationResponse(
        UUID id, UUID delegatorAccountId, String delegatorName,
        UUID delegateAccountId, String delegateName,
        UUID academicUnitId, String unitName, String scopeType,
        List<String> permissions, String reason,
        LocalDate startsOn, LocalDate endsOn, boolean active, Instant revokedAt
    ) {}

    public record ApprovalStepRequest(
        int stepOrder,
        @NotBlank @Size(max = 120) String stepName,
        @NotBlank @Size(max = 60) String approverRole,
        @Size(max = 100) String requiredPermission,
        boolean allowReturn,
        boolean allowDelegate,
        Integer slaHours
    ) {}

    public record ApprovalWorkflowRequest(
        @NotBlank @Size(max = 60) String code,
        @NotBlank @Size(max = 140) String name,
        @NotBlank @Size(max = 40) String moduleKey,
        @NotBlank @Size(max = 30) String scopeLevel,
        UUID academicUnitId,
        boolean sequential,
        @NotEmpty List<ApprovalStepRequest> steps
    ) {}

    public record ApprovalWorkflowStepResponse(
        UUID id, int stepOrder, String stepName, String approverRole,
        String requiredPermission, boolean allowReturn, boolean allowDelegate, Integer slaHours
    ) {}

    public record ApprovalWorkflowResponse(
        UUID id, String code, String name, String moduleKey, String scopeLevel, UUID academicUnitId,
        boolean sequential, boolean active, int version, List<ApprovalWorkflowStepResponse> steps
    ) {}

    public record ApprovalWorkflowRevisionRequest(
        @NotBlank @Size(max = 140) String name,
        boolean sequential,
        @NotEmpty List<ApprovalStepRequest> steps
    ) {}

    public record ApprovalSubmitRequest(
        @NotBlank String workflowCode,
        @NotBlank @Size(max = 60) String entityType,
        @NotBlank @Size(max = 80) String entityId,
        UUID academicUnitId,
        @NotBlank @Size(max = 180) String title,
        @Size(max = 1000) String summary
    ) {}

    public record ApprovalDecisionRequest(
        @NotBlank String decision,
        @NotBlank @Size(max = 500) String comment
    ) {}

    public record ApprovalActionResponse(
        UUID id, int stepOrder, UUID actorUserId, String actorName,
        String decision, String comment, Instant actedAt
    ) {}

    public record ApprovalAttachmentResponse(
        UUID id, String fileName, String contentType, long size, UUID uploadedBy, Instant uploadedAt
    ) {}

    public record ApprovalInstanceResponse(
        UUID id, UUID workflowId, int workflowVersion, String workflowCode, String workflowName,
        String entityType, String entityId, UUID academicUnitId, String unitName,
        String title, String summary, UUID requestedBy, String requesterName,
        int currentStepOrder, String currentStepName, String status,
        Instant createdAt, Instant updatedAt, Instant slaEscalatedAt,
        List<ApprovalActionResponse> actions
    ) {}

    public record CourseCoverageRequest(
        @NotNull UUID offeringId,
        UUID academicUnitId,
        UUID lecturerAccountId,
        @NotBlank @Size(max = 180) String topicTitle,
        @NotNull LocalDate plannedDate,
        @Size(max = 500) String notes
    ) {}

    public record CourseCoverageUpdateRequest(
        @NotBlank String status,
        LocalDate actualDate,
        @Size(max = 500) String delayReason,
        @Size(max = 500) String notes
    ) {}

    public record CourseCoverageResponse(
        UUID id, UUID offeringId, String offeringLabel, UUID academicUnitId, String unitName,
        UUID lecturerAccountId, String lecturerName, String topicTitle,
        LocalDate plannedDate, LocalDate actualDate, String status,
        String delayReason, String notes, Instant updatedAt
    ) {}

    public record GovernanceMeetingRequest(
        @NotNull UUID academicUnitId,
        @NotBlank String scopeLevel,
        @NotBlank @Size(max = 180) String title,
        @NotNull Instant scheduledAt,
        @Size(max = 140) String location,
        @Size(max = 2000) String agenda
    ) {}

    public record GovernanceMeetingMinutesRequest(
        @NotBlank @Size(max = 4000) String minutes,
        @Size(max = 1000) String attendanceSummary,
        @NotBlank String status
    ) {}

    public record GovernanceResolutionRequest(
        @NotBlank @Size(max = 40) String resolutionNumber,
        @NotBlank @Size(max = 180) String title,
        @Size(max = 1000) String description,
        UUID assignedToAccountId,
        LocalDate dueOn
    ) {}

    public record GovernanceResolutionResponse(
        UUID id, UUID meetingId, String resolutionNumber, String title,
        String description, UUID assignedToAccountId, String assigneeName,
        LocalDate dueOn, String status, Instant completedAt
    ) {}

    public record GovernanceMeetingResponse(
        UUID id, UUID academicUnitId, String unitName, String scopeLevel,
        String title, Instant scheduledAt, String location, String agenda,
        String minutes, String attendanceSummary, String status,
        List<GovernanceResolutionResponse> resolutions
    ) {}

    public record AcademicWorkPlanRequest(
        @NotNull UUID academicUnitId,
        UUID academicPeriodId,
        @NotBlank String planType,
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 2000) String objectives
    ) {}

    public record AcademicWorkPlanResponse(
        UUID id, UUID academicUnitId, String unitName, UUID academicPeriodId,
        String planType, String title, String objectives, String status, Instant createdAt
    ) {}

    public record ProgrammeAccreditationRequest(
        @NotNull UUID programmeId,
        UUID academicUnitId,
        @NotBlank @Size(max = 140) String accreditingBody,
        @Size(max = 80) String referenceNumber,
        @NotBlank String status,
        LocalDate accreditedOn,
        LocalDate expiresOn,
        LocalDate nextReviewOn,
        @Size(max = 1000) String notes,
        @Size(max = 2000) String recommendations
    ) {}

    public record ProgrammeAccreditationResponse(
        UUID id, UUID programmeId, String programmeLabel, UUID academicUnitId, String unitName,
        String accreditingBody, String referenceNumber, String status,
        LocalDate accreditedOn, LocalDate expiresOn, LocalDate nextReviewOn, String notes,
        String recommendations
    ) {}

    public record StaffDevelopmentRequest(
        @NotNull UUID accountId,
        UUID academicUnitId,
        @NotBlank String recordType,
        @NotBlank @Size(max = 180) String title,
        @Size(max = 160) String providerOrInstitution,
        @NotBlank String status,
        LocalDate startsOn,
        LocalDate completedOn,
        @Size(max = 1000) String notes
    ) {}

    public record StaffDevelopmentResponse(
        UUID id, UUID accountId, String staffName, UUID academicUnitId, String unitName,
        String recordType, String title, String providerOrInstitution,
        String status, LocalDate startsOn, LocalDate completedOn, String notes
    ) {}

    public record UnitResourceRequestBody(
        @NotNull UUID academicUnitId,
        @NotBlank String requestType,
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 1000) String justification,
        BigDecimal estimatedAmount,
        @Size(max = 3) String currency,
        @NotBlank String priority
    ) {}

    public record UnitResourceRequestResponse(
        UUID id, UUID academicUnitId, String unitName, String requestType,
        String title, String justification, BigDecimal estimatedAmount,
        String currency, String priority, String status,
        UUID requestedBy, String requesterName, Instant createdAt
    ) {}

    public record AcademicRiskRequest(
        @NotNull UUID academicUnitId,
        @NotBlank @Size(max = 180) String title,
        @NotBlank String category,
        @NotBlank String severity,
        @NotBlank @Size(max = 1000) String mitigationPlan,
        UUID ownerAccountId,
        @NotNull LocalDate identifiedOn
    ) {}

    public record AcademicRiskResponse(
        UUID id, UUID academicUnitId, String unitName, String title,
        String category, String severity, String mitigationPlan,
        UUID ownerAccountId, String ownerName, String status, LocalDate identifiedOn
    ) {}

    public record AcademicPartnershipRequest(
        @NotNull UUID academicUnitId,
        @NotBlank @Size(max = 180) String partnerName,
        @NotBlank @Size(max = 40) String partnershipType,
        @NotBlank @Size(max = 1000) String scopeSummary,
        @NotNull LocalDate startsOn,
        LocalDate endsOn
    ) {}

    public record AcademicPartnershipResponse(
        UUID id, UUID academicUnitId, String unitName, String partnerName,
        String partnershipType, String scopeSummary, LocalDate startsOn, LocalDate endsOn, String status
    ) {}

    public record ResearchPublicationRequest(
        @NotNull UUID academicUnitId,
        @NotNull UUID leadAccountId,
        @NotBlank @Size(max = 240) String title,
        @NotBlank @Size(max = 180) String publicationVenue,
        int publicationYear,
        @Size(max = 100) String doiOrIsbn
    ) {}

    public record ResearchPublicationResponse(
        UUID id, UUID academicUnitId, String unitName, UUID leadAccountId, String leadName,
        String title, String publicationVenue, int publicationYear, String doiOrIsbn, String status
    ) {}

    public record ResearchFundingRequestBody(
        @NotNull UUID academicUnitId,
        @NotBlank @Size(max = 180) String projectTitle,
        @NotBlank @Size(max = 160) String funderName,
        @NotNull BigDecimal requestedAmount,
        @NotBlank @Size(max = 3) String currency,
        @NotNull LocalDate submittedOn
    ) {}

    public record ResearchFundingResponse(
        UUID id, UUID academicUnitId, String unitName, UUID applicantAccountId, String applicantName,
        String projectTitle, String funderName, BigDecimal requestedAmount, String currency,
        String status, LocalDate submittedOn
    ) {}

    public record AcademicAdvisingRequest(
        @NotNull UUID studentId,
        @NotNull UUID academicUnitId,
        UUID advisorAccountId,
        @NotBlank String caseType,
        @NotBlank @Size(max = 1000) String summary,
        @Size(max = 1000) String recommendation
    ) {}

    public record AcademicAdvisingResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicUnitId, String unitName,
        UUID advisorAccountId, String advisorName, String caseType, String summary,
        String recommendation, String status, Instant createdAt
    ) {}

    public record ProjectDefenceRequest(
        @NotNull UUID researchProjectId,
        @NotNull UUID academicUnitId,
        @NotNull Instant scheduledAt,
        @NotBlank @Size(max = 140) String venue,
        @Size(max = 140) String panelChair
    ) {}

    public record ProjectDefenceResponse(
        UUID id, UUID researchProjectId, UUID academicUnitId, String unitName,
        Instant scheduledAt, String venue, String panelChair, String outcome, String status
    ) {}

    public record DelayedCoverageNotificationResult(int flaggedCount) {}

    public record CampusOption(UUID id, String code, String name) {}

    public record CampusStudentSummaryRow(
        UUID campusId, String code, String name, long studentCount
    ) {}

    public record WelfareCaseSummaryRow(
        UUID id, String reference, String title, String status
    ) {}

    public record DeanOfStudentsDashboardResponse(
        UUID selectedCampusId,
        String selectedCampusName,
        long totalStudents,
        long openWelfareCases,
        long openAdvisingCases,
        long activeInternships,
        long pendingClearances,
        List<CampusOption> campuses,
        List<CampusStudentSummaryRow> campusBreakdown,
        List<WelfareCaseSummaryRow> recentWelfareCases
    ) {}
}
