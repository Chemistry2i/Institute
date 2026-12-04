package com.server.TIMS.studentworkflows.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StudentWorkflowDtos {
    private StudentWorkflowDtos() {}

    public record ProgrammeChangeCreateRequest(
        UUID studentId,
        @NotNull UUID toProgrammeId,
        @NotBlank @Size(max = 1000) String reason
    ) {}

    public record ProgrammeChangeDecisionRequest(
        @NotBlank String status,
        @Size(max = 500) String decisionNotes,
        @Size(max = 500) String academicEligibilityNotes,
        @Size(max = 500) String creditTransferNotes
    ) {}

    public record ProgrammeChangeResponse(
        UUID id, UUID studentId, String studentLabel, UUID fromProgrammeId, String fromProgrammeLabel,
        UUID toProgrammeId, String toProgrammeLabel, String reason,
        String academicEligibilityNotes, String creditTransferNotes,
        String status, String decisionNotes, Instant reviewedAt, Instant createdAt
    ) {}

    public record CourseAddDropCreateRequest(
        UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotBlank String actionType,
        @NotBlank @Size(max = 600) String reason
    ) {}

    public record CourseAddDropDecisionRequest(
        @NotBlank String status,
        boolean prerequisiteChecked,
        boolean creditLimitChecked,
        @Size(max = 500) String decisionNotes
    ) {}

    public record CourseAddDropResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId, String periodLabel,
        UUID courseUnitId, String courseLabel, String actionType, String reason,
        boolean prerequisiteChecked, boolean creditLimitChecked,
        String status, String decisionNotes, Instant reviewedAt, Instant createdAt
    ) {}

    public record CreditTransferCreateRequest(
        UUID studentId,
        @NotBlank @Size(max = 200) String previousInstitution,
        @NotBlank @Size(max = 200) String previousProgramme,
        @NotBlank @Size(max = 80) String previousCourseCode,
        @NotBlank @Size(max = 200) String previousCourseTitle,
        @NotBlank @Size(max = 20) String previousGrade,
        @Min(1) int creditsRequested,
        @NotNull UUID targetCourseUnitId
    ) {}

    public record CreditTransferDecisionRequest(
        @NotBlank String status,
        @Size(max = 500) String decisionNotes
    ) {}

    public record CreditTransferResponse(
        UUID id, UUID studentId, String studentLabel,
        String previousInstitution, String previousProgramme,
        String previousCourseCode, String previousCourseTitle, String previousGrade,
        int creditsRequested, UUID targetCourseUnitId, String targetCourseLabel,
        String exemptionReference, String status, String decisionNotes, Instant createdAt
    ) {}

    public record RetakeCreateRequest(
        UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotBlank String examType,
        @Min(1) int attemptNumber,
        BigDecimal feeAmount,
        @Size(max = 500) String notes
    ) {}

    public record RetakeResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId, String periodLabel,
        UUID courseUnitId, String courseLabel, String examType, int attemptNumber,
        BigDecimal feeAmount, String status, String notes, Instant createdAt
    ) {}

    public record SpecialExamCreateRequest(
        UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotBlank @Size(max = 800) String reason,
        @Size(max = 255) String supportingReference
    ) {}

    public record SpecialExamDecisionRequest(
        @NotBlank String status,
        LocalDate scheduledDate,
        @Size(max = 160) String venue,
        @Size(max = 500) String decisionNotes
    ) {}

    public record SpecialExamResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId, String periodLabel,
        UUID courseUnitId, String courseLabel, String reason, String supportingReference,
        LocalDate scheduledDate, String venue, String status, String decisionNotes, Instant createdAt
    ) {}

    public record ResultsAppealCreateRequest(
        UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotBlank @Size(max = 20) String originalGrade,
        @NotBlank @Size(max = 800) String reason
    ) {}

    public record ResultsAppealDecisionRequest(
        @NotBlank String status,
        @Size(max = 20) String amendedGrade,
        @Size(max = 500) String decisionNotes
    ) {}

    public record ResultsAppealResponse(
        UUID id, String appealReference, UUID studentId, String studentLabel,
        UUID academicPeriodId, String periodLabel, UUID courseUnitId, String courseLabel,
        String originalGrade, String amendedGrade, String reason,
        String status, String decisionNotes, Instant createdAt
    ) {}

    public record DefermentCreateRequest(
        UUID studentId,
        @NotBlank String requestType,
        @NotNull UUID academicPeriodId,
        @Size(max = 80) String expectedReturnPeriod,
        @NotBlank @Size(max = 800) String reason
    ) {}

    public record DefermentDecisionRequest(
        @NotBlank String status,
        @Size(max = 500) String decisionNotes
    ) {}

    public record DefermentResponse(
        UUID id, UUID studentId, String studentLabel, String requestType,
        UUID academicPeriodId, String periodLabel, String expectedReturnPeriod,
        String reason, String status, String decisionNotes, Instant createdAt
    ) {}

    public record DisciplinaryCreateRequest(
        @NotNull UUID studentId,
        @NotBlank @Size(max = 80) String category,
        @NotNull LocalDate incidentDate,
        @NotBlank @Size(max = 1000) String summary,
        LocalDate hearingDate
    ) {}

    public record DisciplinaryUpdateRequest(
        @NotBlank String status,
        LocalDate hearingDate,
        @Size(max = 500) String outcome
    ) {}

    public record DisciplinaryResponse(
        UUID id, String caseReference, UUID studentId, String studentLabel,
        String category, LocalDate incidentDate, String summary,
        LocalDate hearingDate, String outcome, String status, Instant createdAt
    ) {}

    public record ComplaintCreateRequest(
        UUID studentId,
        @NotBlank @Size(max = 80) String category,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 1200) String description
    ) {}

    public record ComplaintResolveRequest(
        @NotBlank String status,
        @Size(max = 120) String assignedUnit,
        @Size(max = 800) String resolutionNotes
    ) {}

    public record ComplaintResponse(
        UUID id, String ticketReference, UUID studentId, String studentLabel,
        String category, String subject, String description,
        String assignedUnit, String resolutionNotes, String status,
        Instant resolvedAt, Instant createdAt
    ) {}

    public record ExamPaperCreateRequest(
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotBlank @Size(max = 200) String title,
        @Min(1) int versionNumber,
        @Size(max = 600) String moderationNotes
    ) {}

    public record ExamPaperModerateRequest(
        @NotBlank String status,
        @Size(max = 600) String moderationNotes
    ) {}

    public record ExamPaperResponse(
        UUID id, UUID academicPeriodId, String periodLabel, UUID courseUnitId, String courseLabel,
        String title, int versionNumber, String moderationNotes, String status, Instant createdAt
    ) {}

    public record ExamTimetableCreateRequest(
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotNull LocalDate examDate,
        @NotBlank @Size(max = 20) String startTime,
        @NotBlank @Size(max = 20) String endTime,
        @NotBlank @Size(max = 160) String venue,
        @Size(max = 160) String invigilatorName
    ) {}

    public record ExamTimetableResponse(
        UUID id, UUID academicPeriodId, String periodLabel, UUID courseUnitId, String courseLabel,
        LocalDate examDate, String startTime, String endTime, String venue,
        String invigilatorName, String status, Instant createdAt
    ) {}

    public record MyStudentWorkflowsSummary(
        List<ProgrammeChangeResponse> programmeChanges,
        List<CourseAddDropResponse> courseAddDrops,
        List<CreditTransferResponse> creditTransfers,
        List<RetakeResponse> retakes,
        List<SpecialExamResponse> specialExams,
        List<ResultsAppealResponse> resultsAppeals,
        List<DefermentResponse> deferments,
        List<ComplaintResponse> complaints,
        List<ProbationResponse> probationRecords,
        List<ProfileChangeResponse> profileChanges
    ) {}

    public record ProbationCreateRequest(
        @NotNull UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull BigDecimal gpa,
        @NotBlank String standing,
        @Size(max = 1000) String improvementPlan,
        @Size(max = 500) String notes
    ) {}

    public record ProbationUpdateRequest(
        String standing,
        String status,
        @Size(max = 1000) String improvementPlan,
        @Size(max = 500) String notes
    ) {}

    public record ProbationResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId, String periodLabel,
        BigDecimal gpa, String standing, String improvementPlan, String status, String notes, Instant createdAt
    ) {}

    public record ProfileChangeCreateRequest(
        UUID studentId,
        @NotBlank @Size(max = 60) String fieldName,
        @Size(max = 255) String currentValue,
        @NotBlank @Size(max = 255) String requestedValue,
        @NotBlank @Size(max = 600) String reason,
        @Size(max = 255) String supportingReference
    ) {}

    public record ProfileChangeDecisionRequest(
        @NotBlank String status,
        @Size(max = 500) String decisionNotes
    ) {}

    public record ProfileChangeResponse(
        UUID id, UUID studentId, String studentLabel, String fieldName,
        String currentValue, String requestedValue, String reason,
        String supportingReference, String status, String decisionNotes, Instant createdAt
    ) {}

    public record ProbationEvaluationSummary(
        UUID academicPeriodId, int studentsEvaluated, int probationFlagged, int discontinuationRecommended
    ) {}

    public record DegreeAuditCourse(
        String courseCode, String courseTitle, int credits, String grade, BigDecimal gradePoints, boolean passed
    ) {}

    public record DegreeAuditResponse(
        UUID studentId, String studentLabel, String programmeLabel, UUID curriculumId,
        int requiredCredits, int earnedCredits, int remainingCredits,
        BigDecimal cumulativeGpa, boolean graduationEligible, List<DegreeAuditCourse> courses
    ) {
        public DegreeAuditResponse(UUID studentId, String studentLabel, String programmeLabel,
                int requiredCredits, int earnedCredits, int remainingCredits, BigDecimal cumulativeGpa,
                boolean graduationEligible, List<DegreeAuditCourse> courses) {
            this(studentId, studentLabel, programmeLabel, null, requiredCredits, earnedCredits,
                remainingCredits, cumulativeGpa, graduationEligible, courses);
        }
    }
}
