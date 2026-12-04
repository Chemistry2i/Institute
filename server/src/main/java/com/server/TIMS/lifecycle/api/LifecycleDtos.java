package com.server.TIMS.lifecycle.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class LifecycleDtos {
    private LifecycleDtos() {}

    public record ClearancePolicyRequest(
        @NotBlank String activityType,
        @NotNull BigDecimal minPaymentPercent,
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
        List<ExamPermitResponse> examPermits
    ) {}
}
