package com.server.TIMS.institutionalops.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class GapBudgetPayrollDtos {
    private GapBudgetPayrollDtos() {}

    public record BudgetAllocationCreateRequest(
        @NotNull UUID budgetId,
        @NotBlank @Size(max = 30) String academicYear,
        @NotBlank @Size(max = 160) String unitOrDepartment,
        @NotNull @DecimalMin(value = "0.01") BigDecimal allocatedAmount,
        @Size(max = 12) String currency
    ) {}

    public record BudgetAllocationResponse(
        UUID id, UUID budgetId, String academicYear, String unitOrDepartment,
        BigDecimal allocatedAmount, String currency, String status, UUID approvedBy, Instant createdAt
    ) {}

    public record BudgetRevisionCreateRequest(
        @NotNull UUID budgetId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal newAmount,
        @NotBlank @Size(max = 1000) String reason
    ) {}

    public record BudgetRevisionResponse(
        UUID id, UUID budgetId, BigDecimal previousAmount, BigDecimal newAmount, String reason,
        UUID requestedBy, UUID approvedBy, String status, Instant createdAt
    ) {}

    public record EncumbranceCheckRequest(
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount
    ) {}

    public record EncumbranceCheckResponse(
        UUID budgetId, BigDecimal amount, BigDecimal allocatedAmount,
        BigDecimal committedAmount, BigDecimal spentAmount, BigDecimal availableAmount
    ) {}

    public record PayrollPeriodCreateRequest(
        @NotBlank @Size(max = 80) String periodLabel,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd,
        @NotNull LocalDate payDate,
        @Size(max = 12) String currency,
        UUID payrollRunId
    ) {}

    public record PayrollPeriodResponse(
        UUID id, String periodLabel, LocalDate periodStart, LocalDate periodEnd, LocalDate payDate,
        String currency, String status, UUID payrollRunId, Instant createdAt,
        String disbursementReference, Instant disbursedAt, UUID disbursedBy
    ) {}

    public record PayrollDisbursementRequest(
        @NotBlank @Size(max = 100) String reference
    ) {}

    public record BudgetVarianceRow(
        UUID budgetId, String academicYear, String unitOrDepartment, String category, String status,
        BigDecimal allocatedAmount, BigDecimal approvedRevisionDelta, BigDecimal committedAmount,
        BigDecimal spentAmount, BigDecimal availableAmount, BigDecimal varianceAmount,
        BigDecimal utilizationPercent, String currency
    ) {}

    public record BudgetVarianceResponse(
        List<BudgetVarianceRow> rows, BigDecimal totalAllocated, BigDecimal totalCommitted,
        BigDecimal totalSpent, BigDecimal totalAvailable, BigDecimal overallUtilizationPercent
    ) {}

    public record PayrollPeriodStatusRequest(
        @NotBlank String status
    ) {}

    public record PayrollApprovalCreateRequest(
        @NotBlank String decision,
        @Size(max = 1000) String comment
    ) {}

    public record PayrollApprovalResponse(
        UUID id, UUID payrollPeriodId, UUID approverId, String decision, String comment,
        Instant decidedAt, Instant createdAt
    ) {}

    public record PayslipCreateRequest(
        @NotNull UUID payrollItemId,
        UUID payrollPeriodId,
        @Size(max = 500) String pdfStorageKey
    ) {}

    public record PayslipResponse(
        UUID id, UUID payrollItemId, UUID payrollPeriodId, UUID staffAccountId,
        BigDecimal netPay, String currency, Instant generatedAt, String pdfStorageKey, Instant createdAt
    ) {}
}
