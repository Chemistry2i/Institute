package com.server.TIMS.procurement.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ProcurementPlanningDtos {
    private ProcurementPlanningDtos() {}

    public record ProcurementPlanCreateRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 30) String academicYear,
        @NotBlank @Size(max = 160) String department,
        @NotNull @DecimalMin(value = "0") BigDecimal estimatedValue,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency
    ) {}

    public record ProcurementPlanResponse(
        UUID id, String code, String title, String academicYear, String department,
        BigDecimal estimatedValue, String currency, String status, UUID preparedBy, Instant createdAt
    ) {}

    public record SupplierQuotationCreateRequest(
        @NotNull UUID supplierId,
        UUID requisitionId,
        @NotBlank @Size(max = 100) String quotationReference,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        LocalDate validityDate
    ) {}

    public record SupplierQuotationResponse(
        UUID id, UUID supplierId, UUID requisitionId, String quotationReference, BigDecimal amount,
        String currency, LocalDate validityDate, String status, Instant submittedAt, Instant createdAt
    ) {}

    public record QuotationComparisonRow(
        UUID quotationId, UUID supplierId, String quotationReference, BigDecimal amount, String currency,
        LocalDate validityDate, String status, int rank, boolean lowest, BigDecimal premiumOverLowest
    ) {}

    public record QuotationComparisonResponse(
        UUID requisitionId, int quotationCount, UUID lowestQuotationId, BigDecimal lowestAmount,
        BigDecimal highestAmount, String currency, BigDecimal potentialSavings,
        List<QuotationComparisonRow> rows
    ) {}

    public record SupplierPaymentCreateRequest(
        @NotNull UUID supplierInvoiceId,
        UUID purchaseOrderId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amountPaid,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @NotNull LocalDate paymentDate,
        @NotBlank @Size(max = 100) String paymentReference
    ) {}

    public record SupplierPaymentResponse(
        UUID id, UUID supplierInvoiceId, UUID purchaseOrderId, BigDecimal amountPaid, String currency,
        LocalDate paymentDate, String paymentReference, UUID paidBy, String status, Instant createdAt
    ) {}
}
