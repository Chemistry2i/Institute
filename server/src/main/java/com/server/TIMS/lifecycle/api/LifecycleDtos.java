package com.server.TIMS.lifecycle.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class LifecycleDtos {
    private LifecycleDtos() {}

    public record ClearancePolicyRequest(
        @NotBlank String activityType,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2)
        BigDecimal minPaymentPercent,
        boolean allowApprovedPaymentPlan,
        boolean requireNoFinancialHold,
        BigDecimal minAttendancePercent,
        boolean active
    ) {}

    public record ClearancePolicyResponse(
        UUID id, String activityType, BigDecimal minPaymentPercent,
        boolean allowApprovedPaymentPlan, boolean requireNoFinancialHold,
        BigDecimal minAttendancePercent, boolean active, Instant updatedAt
    ) {}

    public record FinancialHoldRequest(
        @NotNull UUID studentId,
        @NotBlank @Size(max = 500) String reason
    ) {}

    public record ReleaseHoldRequest(@NotBlank @Size(max = 500) String releaseNote) {}

    public record FinancialHoldResponse(
        UUID id, UUID studentId, String studentLabel, String reason,
        UUID placedBy, Instant placedAt, boolean active,
        UUID releasedBy, Instant releasedAt, String releaseNote
    ) {}

    public record PaymentPlanRequest(
        @NotNull UUID studentId,
        @NotNull UUID academicPeriodId,
        @NotNull BigDecimal agreedAmount,
        @NotBlank @Size(max = 3) String currency,
        int instalmentsCount,
        @NotNull LocalDate nextDueOn,
        @Size(max = 500) String notes
    ) {}

    public record PaymentPlanResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId,
        BigDecimal agreedAmount, String currency, int instalmentsCount,
        LocalDate nextDueOn, String status, String notes, Instant createdAt
    ) {}

    public record FinancialClearanceResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId,
        String activityType, BigDecimal totalAssessed, BigDecimal totalPaid,
        BigDecimal outstandingBalance, String status, boolean eligible,
        Instant evaluatedAt, String notes
    ) {}

    public record SemesterRegistrationRequest(
        @NotNull UUID studentId,
        @NotNull UUID academicPeriodId,
        int yearOfStudy
    ) {}

    public record SemesterRegistrationResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId,
        String periodLabel, UUID programmeId, String programmeLabel,
        int yearOfStudy, boolean academicEligible, String financialStatus,
        String status, String confirmationReference, Instant registeredAt
    ) {}

    public record ExamSessionRequest(
        @NotNull UUID academicPeriodId,
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 160) String title,
        @NotNull LocalDate startsOn,
        @NotNull LocalDate endsOn
    ) {}

    public record ExamSessionResponse(
        UUID id, UUID academicPeriodId, String periodLabel, String code,
        String title, LocalDate startsOn, LocalDate endsOn, String status
    ) {}

    public record ExamPermitRequest(
        @NotNull UUID sessionId,
        @NotNull UUID studentId
    ) {}

    public record RevokePermitRequest(@NotBlank @Size(max = 500) String reason) {}

    public record ExamPermitResponse(
        UUID id, UUID sessionId, String sessionTitle, UUID studentId, String studentLabel,
        UUID academicPeriodId, String permitNumber, String verificationCode,
        String eligibilityStatus, String academicStatus, String financialStatus,
        List<String> courseCodes, String reason, String revokedReason,
        Instant issuedAt, Instant revokedAt
    ) {}

    public record PermitVerificationResponse(
        boolean valid, String permitNumber, String eligibilityStatus,
        String sessionTitle, String studentNumber, String message
    ) {}

    public record StudentLifecycleSummaryResponse(
        UUID studentId,
        String studentNumber,
        String studentName,
        List<FinancialClearanceResponse> clearances,
        List<FinancialHoldResponse> activeHolds,
        List<SemesterRegistrationResponse> semesterRegistrations,
        List<ExamPermitResponse> examPermits,
        List<FeeAssessmentResponse> feeAssessments,
        EnrolmentVerificationResponse enrolmentVerification,
        List<ProofOfEnrolmentResponse> proofOfEnrolments
    ) {}

    public record FeeCategoryRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 300) String description,
        boolean compulsory,
        boolean recurring
    ) {}

    public record FeeCategoryResponse(
        UUID id, String code, String name, String description,
        boolean compulsory, boolean recurring, boolean active
    ) {}

    public record FeeAssessmentRequest(
        @NotNull UUID studentId,
        @NotNull UUID academicPeriodId,
        int yearOfStudy
    ) {}

    public record FeeAssessmentResponse(
        UUID id, UUID studentId, String studentLabel, UUID academicPeriodId, String periodLabel,
        UUID programmeId, String programmeLabel, int yearOfStudy,
        BigDecimal tuitionAmount, BigDecimal compulsoryAmount, BigDecimal optionalAmount,
        BigDecimal previousBalance, BigDecimal discountOrScholarship, BigDecimal totalAssessed,
        String currency, String status, Instant assessedAt
    ) {}

    public record PaymentPlanInstalmentResponse(
        UUID id, UUID paymentPlanId, int instalmentNumber, LocalDate dueOn,
        BigDecimal amount, BigDecimal paidAmount, String status, Instant paidAt,
        UUID paymentReceiptId, String paymentReference
    ) {}

    public record PaymentPlanInstalmentPaymentRequest(
        @NotBlank @jakarta.validation.constraints.Size(max = 60) String paymentReference,
        @NotBlank @jakarta.validation.constraints.Size(max = 100) String idempotencyKey,
        @NotNull BigDecimal amount,
        @NotBlank @jakarta.validation.constraints.Size(max = 30) String paymentMethod
    ) {}

    public record EnrolmentVerificationRequest(
        @NotNull UUID studentId,
        boolean identityVerified,
        boolean documentsVerified,
        boolean offerConditionsSatisfied,
        @Size(max = 500) String notes
    ) {}

    public record EnrolmentVerificationResponse(
        UUID id, UUID studentId, String studentLabel,
        boolean offerAccepted, boolean identityVerified, boolean documentsVerified,
        boolean studentNumberAssigned, boolean enrolmentApproved, boolean initialFinanceCleared,
        String status, Instant verifiedAt, String notes,
        UUID admissionApplicationId, UUID academicPeriodId,
        boolean profileConfirmed, boolean offerConditionsSatisfied,
        String applicationReference, String applicantName, String programmeLabel,
        String intakeLabel, boolean offerConditional, String offerConditions,
        List<EnrolmentDocumentResponse> documents
    ) {
        public EnrolmentVerificationResponse(UUID id, UUID studentId, String studentLabel,
                boolean offerAccepted, boolean identityVerified, boolean documentsVerified,
                boolean studentNumberAssigned, boolean enrolmentApproved, boolean initialFinanceCleared,
                String status, Instant verifiedAt, String notes) {
            this(id, studentId, studentLabel, offerAccepted, identityVerified, documentsVerified,
                studentNumberAssigned, enrolmentApproved, initialFinanceCleared, status, verifiedAt, notes,
                null, null, false, true, null, null, null, null, false, null, List.of());
        }
    }

    public record EnrolmentDocumentResponse(UUID id, String name, String status,
                                            boolean required, String fileName) {}

    public record ProofOfEnrolmentRequest(@NotNull UUID studentId) {}

    public record ProofOfEnrolmentResponse(
        UUID id, UUID studentId, String studentLabel, UUID enrolmentVerificationId,
        String documentNumber, String verificationCode, String status,
        int versionNumber, String revokedReason, Instant issuedAt
    ) {}

    public record RegistrationRequirementRequest(
        @NotNull UUID academicPeriodId,
        boolean requireActiveStudent,
        boolean requireEnrolmentVerified,
        boolean requireFinancialClearance,
        boolean lateRegistrationAllowed,
        LocalDate registrationDeadline
    ) {}

    public record RegistrationRequirementResponse(
        UUID id, UUID academicPeriodId, String periodLabel,
        boolean requireActiveStudent, boolean requireEnrolmentVerified,
        boolean requireFinancialClearance, boolean lateRegistrationAllowed,
        LocalDate registrationDeadline, Instant updatedAt
    ) {}

    public record BulkExamPermitResponse(
        int evaluatedCount, int generatedCount, int ineligibleCount
    ) {}

    public record UnifiedDocumentVerificationResponse(
        boolean valid, String documentType, String documentNumber,
        String status, String holderNumber, String message
    ) {}

    public record InstitutionalLifecycleDashboardResponse(
        BigDecimal totalAssessedFees,
        BigDecimal totalConfirmedPayments,
        BigDecimal totalOutstandingBalances,
        long activeFinancialHolds,
        long activePaymentPlans,
        long registeredStudents,
        long pendingSemesterRegistrations,
        long examSessionsCount,
        long permitsGenerated,
        long permitsRevoked,
        long graduationClearedCount,
        long graduationPendingCount
    ) {}

    public record RegistrationPeriodRequest(
        @NotNull UUID academicPeriodId,
        @NotNull LocalDate opensOn,
        @NotNull LocalDate closesOn,
        LocalDate lateClosesOn,
        boolean active,
        @Size(max = 500) String notes
    ) {}

    public record RegistrationPeriodResponse(
        UUID id, UUID academicPeriodId, String periodLabel,
        LocalDate opensOn, LocalDate closesOn, LocalDate lateClosesOn,
        boolean active, String notes, Instant createdAt
    ) {}

    public record StudentEnrolmentSelfVerifyRequest(
        @Size(max = 500) String notes
    ) {}

    public record BulkDocumentRequest(
        @NotBlank String documentType,
        UUID academicPeriodId,
        UUID sessionId
    ) {}

    public record BulkDocumentResponse(
        String documentType, int evaluatedCount, int generatedCount, int skippedCount, List<String> skippedReasons
    ) {}

    public record ExamCheckInRequest(
        @NotBlank String code,
        UUID examinationScheduleId,
        @Size(max = 500) String notes
    ) {}

    public record ExamCheckInResponse(
        boolean allowed, String permitNumber, String studentLabel, String sessionTitle,
        String status, String message, Instant checkedInAt
    ) {}
}
