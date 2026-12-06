package com.server.TIMS.institutionalops.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.List;

public final class InstitutionalOpsDtos {
    private InstitutionalOpsDtos() {}

    public record InstitutionalRulesRequest(
        @NotNull BigDecimal minProbationGpa,
        @Min(1) int maxConsecutiveProbations,
        @Min(1) int maxCreditsPerSemester,
        @NotNull BigDecimal retakeFeeAmount,
        @NotNull BigDecimal lateRegistrationFeeAmount,
        @NotBlank String retakeGradePolicy,
        @Min(1) int defermentMaxSemesters,
        boolean allowSelfProfileUpdate
    ) {}

    public record InstitutionalRulesResponse(
        UUID id, BigDecimal minProbationGpa, int maxConsecutiveProbations,
        int maxCreditsPerSemester, BigDecimal retakeFeeAmount, BigDecimal lateRegistrationFeeAmount,
        String retakeGradePolicy,
        int defermentMaxSemesters, boolean allowSelfProfileUpdate, Instant updatedAt
    ) {}

    public record BudgetCreateRequest(
        @NotBlank @Size(max = 30) String academicYear,
        @NotBlank @Size(max = 160) String unitOrDepartment,
        @NotBlank @Size(max = 80) String category,
        @NotNull BigDecimal allocatedAmount,
        @Size(max = 12) String currency,
        @Size(max = 500) String notes
    ) {}

    public record BudgetUpdateRequest(
        @NotBlank String status,
        BigDecimal spentAmount
    ) {}

    public record BudgetResponse(
        UUID id, String academicYear, String unitOrDepartment, String category,
        BigDecimal allocatedAmount, BigDecimal committedAmount, BigDecimal spentAmount,
        String currency, String status, String notes, Instant createdAt
    ) {}

    public record PayrollRunCreateRequest(
        @NotBlank @Size(max = 80) String periodLabel,
        @NotNull LocalDate payDate,
        @Size(max = 12) String currency
    ) {}

    public record PayrollRunResponse(
        UUID id, String periodLabel, LocalDate payDate,
        BigDecimal totalGross, BigDecimal totalDeductions, BigDecimal totalNet,
        String currency, String status, Instant createdAt,
        String paymentReference, String settlementNote, Instant paidAt, UUID paidBy
    ) {}

    public record PayrollSettlementRequest(
        @NotBlank @Size(max = 100) String paymentReference,
        @NotBlank @Size(max = 100) String idempotencyKey,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @Size(max = 500) String settlementNote
    ) {}

    public record PayrollItemCreateRequest(
        @NotBlank @Size(max = 160) String staffName,
        @NotBlank @Size(max = 60) String staffNumber,
        @NotNull BigDecimal basicSalary,
        BigDecimal allowances,
        BigDecimal deductions
    ) {}

    public record PayrollItemResponse(
        UUID id, UUID payrollRunId, String staffName, String staffNumber,
        BigDecimal basicSalary, BigDecimal allowances, BigDecimal deductions,
        BigDecimal netPay, String status, Instant createdAt,
        BigDecimal payeAmount, BigDecimal pensionAmount, BigDecimal healthAmount,
        BigDecimal overtimeAllowance, BigDecimal teachingAllowance
    ) {}

    public record PayrollCalculationRequest(@NotNull List<@NotNull PayrollStaffInput> staff) {}

    public record PayrollStaffInput(
        @NotNull UUID accountId, @NotNull BigDecimal basicSalary,
        BigDecimal fixedAllowances, BigDecimal overtimeHours, BigDecimal overtimeHourlyRate,
        BigDecimal teachingAllowance, BigDecimal otherDeductions
    ) {}

    public record PayrollProfileRequest(@NotNull @DecimalMin(value = "0.01") BigDecimal basicSalary,
        @DecimalMin("0.00") BigDecimal fixedAllowances, @DecimalMin("0.00") BigDecimal overtimeHourlyRate,
        @DecimalMin("0.00") BigDecimal teachingAllowance,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency, boolean active) {}

    public record PayrollProfileResponse(UUID accountId, String employeeNumber, String staffName,
        BigDecimal basicSalary, BigDecimal fixedAllowances, BigDecimal overtimeHourlyRate,
        BigDecimal teachingAllowance, String currency, boolean active, Instant updatedAt) {}

    public record StaffAppraisalCreateRequest(
        @NotBlank @Size(max = 160) String staffName,
        @NotBlank @Size(max = 60) String staffNumber,
        @NotBlank @Size(max = 60) String reviewPeriod,
        @NotBlank @Size(max = 1000) String objectivesSummary,
        @Min(0) int score,
        @NotBlank @Size(max = 40) String rating,
        @Size(max = 500) String reviewerNotes
    ) {}

    public record StaffAppraisalResponse(
        UUID id, String staffName, String staffNumber, String reviewPeriod,
        String objectivesSummary, int score, String rating,
        String reviewerNotes, String status, Instant createdAt
    ) {}

    public record StaffMovementCreateRequest(
        @NotBlank @Size(max = 160) String staffName,
        @NotBlank @Size(max = 60) String staffNumber,
        @NotBlank String requestType,
        @NotBlank @Size(max = 160) String currentRoleOrUnit,
        @NotBlank @Size(max = 160) String targetRoleOrUnit,
        @NotBlank @Size(max = 600) String reason
    ) {}

    public record StaffMovementDecisionRequest(
        @NotBlank String status,
        @Size(max = 500) String decisionNotes
    ) {}

    public record StaffMovementResponse(
        UUID id, String staffName, String staffNumber, String requestType,
        String currentRoleOrUnit, String targetRoleOrUnit, String reason,
        String status, String decisionNotes, Instant createdAt
    ) {}

    public record PolicyCreateRequest(
        @NotBlank @Size(max = 60) String policyCode,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 80) String category,
        @Min(1) int versionNumber,
        LocalDate effectiveDate,
        @NotBlank @Size(max = 1200) String summary
    ) {}

    public record PolicyResponse(
        UUID id, String policyCode, String title, String category,
        int versionNumber, LocalDate effectiveDate, String summary,
        String status, Instant createdAt
    ) {}
}
