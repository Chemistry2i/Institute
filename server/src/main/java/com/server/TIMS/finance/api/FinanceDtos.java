package com.server.TIMS.finance.api;

import com.server.TIMS.finance.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.Email;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.UUID;

public final class FinanceDtos {
    private FinanceDtos() {}
    public record FeeItemRequest(@NotBlank @Size(max=30) String code,@NotBlank @Size(max=180) String description,@NotNull @DecimalMin("0.0001") BigDecimal amount){}
    public record FeeScheduleRequest(@NotBlank @Size(max=30) String code,@NotBlank @Size(max=150) String name,
                                     @NotNull UUID academicPeriodId,UUID programmeId,List<UUID> programmeIds,UUID facultyId,UUID departmentId,
                                     UUID programmeVersionId,UUID academicYearId,UUID semesterId,Integer yearOfStudy,
                                     String studyMode,String studentCategory,UUID campusId,String admissionCategory,
                                     @NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
                                     @NotEmpty List<@Valid FeeItemRequest> items){}
    public record FeeItemResponse(UUID id,String code,String description,BigDecimal amount){}
    public record FeeScheduleResponse(UUID id,String code,String name,UUID academicPeriodId,UUID programmeId,
                                      UUID facultyId,UUID departmentId,UUID programmeVersionId,UUID academicYearId,
                                      UUID semesterId,Integer yearOfStudy,String studyMode,String studentCategory,
                                      UUID campusId,String admissionCategory,String currency,boolean active,
                                      List<FeeItemResponse> items){}
    public record CreateInvoiceRequest(@NotBlank @Size(max=40) String invoiceNumber,@NotNull UUID studentId,
                                       @NotNull UUID feeScheduleId,@NotNull LocalDate dueOn){}
    public record InvoiceLineResponse(UUID id,String description,BigDecimal quantity,BigDecimal unitAmount,BigDecimal lineAmount){}
    public record InvoiceResponse(UUID id,String invoiceNumber,UUID studentId,UUID academicPeriodId,String currency,
                                  BigDecimal totalAmount,BigDecimal outstanding,InvoiceStatus status,LocalDate dueOn,List<InvoiceLineResponse> lines){}
    public record StudentLookupResponse(UUID id,String studentNumber,String firstName,String lastName){}
    public record AcademicPeriodLookupResponse(UUID id,String academicYear,String semester,LocalDate startsOn,LocalDate endsOn){}
    public record ProgrammeLookupResponse(UUID id,String code,String name,String faculty,int durationYears){}
    public record AcademicYearLookupResponse(UUID id,String code,String name){}
    public record SemesterLookupResponse(UUID id,UUID academicYearId,String code,String name){}
    public record ProgrammeVersionLookupResponse(UUID id,UUID programmeId,String code,String name){}
    public record PaymentRequest(@NotBlank @Size(max=60) String paymentReference,@NotBlank @Size(max=100) String idempotencyKey,
                                 @NotNull UUID studentId,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
                                 @NotNull @DecimalMin("0.0001") BigDecimal amount,@NotBlank @Size(max=30) String paymentMethod,
                                 @Email @Size(max=180) String sponsorEmail) {
        public PaymentRequest(String paymentReference,String idempotencyKey,UUID studentId,String currency,
                              BigDecimal amount,String paymentMethod) {
            this(paymentReference,idempotencyKey,studentId,currency,amount,paymentMethod,null);
        }
    }
    public record PaymentResponse(UUID id,String paymentReference,UUID studentId,String currency,BigDecimal amount,String paymentMethod,BigDecimal unappliedAmount,boolean reversed,LocalDateTime receivedAt){}
    public record StudentInvoiceCheckoutResponse(String checkoutUrl,String paymentReference,BigDecimal amount,
                                                 String currency,Instant expiresAt){}
    public record StudentInvoicePaymentVerificationRequest(
        @NotBlank @Size(max=60) String paymentReference,
        @NotBlank @Size(max=30) String transactionId){}
    public record StudentInvoicePaymentVerificationResponse(String paymentReference,String status,
        String invoiceNumber,String currency,BigDecimal amount){}
    public record PaymentAllocationResponse(UUID id,UUID paymentId,UUID invoiceId,BigDecimal amount,LocalDateTime allocatedAt){}
    public record AllocationRequest(@NotNull UUID invoiceId,@NotNull @DecimalMin("0.0001") BigDecimal amount){}
    public record PaymentReversalRequest(@NotBlank @Size(max=500) String reason,@NotBlank @Size(max=100) String idempotencyKey){}
    public record LedgerEntryResponse(UUID id,String currency,BigDecimal amount,LedgerEntryType entryType,String sourceType,UUID sourceId,String description,LocalDateTime postedAt){}
    public record AccountStatement(UUID studentId,String currency,BigDecimal balance,List<LedgerEntryResponse> entries){}
    public record AdjustmentRequest(@NotNull UUID studentId,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
                                    @NotNull @DecimalMin("0.0001") BigDecimal amount,@NotNull AdjustmentType type,
                                    @NotBlank @Size(max=500) String reason,@NotBlank @Size(max=100) String idempotencyKey){}
    public record AdjustmentResponse(UUID id,UUID studentId,String currency,BigDecimal amount,AdjustmentType type,String reason,
                                     AdjustmentStatus status,UUID reviewedBy,LocalDateTime reviewedAt,String decisionNote){}
    public record AdjustmentDecision(@NotBlank @Size(max=500) String note,@NotNull Boolean approved){}
    public record RefundRequestDto(@NotNull UUID studentId,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
                                   @NotNull @DecimalMin("0.0001") BigDecimal amount,@NotBlank @Size(max=500) String reason,
                                   @NotBlank @Size(max=100) String idempotencyKey){}
    public record RefundResponse(UUID id,UUID studentId,String currency,BigDecimal amount,String reason,RefundStatus status,
                                 UUID reviewedBy,LocalDateTime reviewedAt,String decisionNote,
                                 String payoutReference,LocalDateTime paidOutAt,UUID paidOutBy) {
        public RefundResponse(UUID id,UUID studentId,String currency,BigDecimal amount,String reason,RefundStatus status,
                              UUID reviewedBy,LocalDateTime reviewedAt,String decisionNote){
            this(id,studentId,currency,amount,reason,status,reviewedBy,reviewedAt,decisionNote,null,null,null);
        }
    }
    public record RefundDecision(@NotBlank @Size(max=500) String note,@NotNull Boolean approved){}
    public record RefundPayoutRequest(@NotBlank @Size(max=100) String payoutReference){}
    public record RefundTransactionResponse(UUID id,UUID refundRequestId,String transactionReference,
                                            BigDecimal amount,String status,LocalDateTime processedAt,LocalDateTime createdAt){}
    public record SponsorshipAllocationResponse(UUID id,UUID sponsorshipId,UUID studentId,UUID academicPeriodId,
                                                BigDecimal allocatedAmount,BigDecimal paidAmount,BigDecimal outstandingAmount,
                                                String status,int disbursementCount,String lastDisbursementReference,
                                                Instant lastDisbursedAt,Instant approvedAt,String notes){}
    public record SponsorshipDisbursementRequest(@NotNull @DecimalMin("0.0001") BigDecimal amount,
                                                 @NotBlank @Size(max=100) String reference){}
    public record ReconciliationLineRequest(@NotBlank @Size(max=100) String externalReference,@NotNull UUID studentId,
                                            String invoiceNumber,@NotNull @DecimalMin("0.0001") BigDecimal amount,
                                            @NotBlank @Size(max=30) String paymentMethod,@Email @Size(max=180) String sponsorEmail) {
        public ReconciliationLineRequest(String externalReference,UUID studentId,String invoiceNumber,
                                         BigDecimal amount,String paymentMethod) {
            this(externalReference,studentId,invoiceNumber,amount,paymentMethod,null);
        }
    }
    public record ReconciliationImportRequest(@NotBlank @Size(max=100) String idempotencyKey,
                                              @NotBlank @Pattern(regexp="[A-Z]{3}") String currency,
                                              @NotEmpty List<@Valid ReconciliationLineRequest> transactions){}
    public record FxSettlementRequest(@NotNull UUID invoiceId,@NotBlank @Pattern(regexp="[A-Za-z]{3}") String sourceCurrency,
                                      @NotNull @DecimalMin("0.0001") BigDecimal sourceAmount,
                                      @NotBlank @Size(max=97) String idempotencyKey,
                                      @NotBlank @Size(max=100) String paymentReference){}
    public record FxSettlementResponse(UUID id,UUID invoiceId,UUID paymentId,String sourceCurrency,
                                       BigDecimal sourceAmount,String targetCurrency,BigDecimal targetAmount,
                                       BigDecimal conversionRate,BigDecimal realizedGainLossUgx,String idempotencyKey,
                                       java.time.Instant createdAt){}
    public record SponsorConsolidatedInvoiceRequest(@NotNull UUID academicPeriodId){}
    public record SponsorConsolidatedInvoiceResponse(UUID id,UUID sponsorshipId,UUID academicPeriodId,
        String sponsorName,String invoiceNumber,String currency,BigDecimal totalAmount,String status,
        java.time.Instant createdAt,List<SponsorConsolidatedInvoiceLineResponse> lines){}
    public record SponsorConsolidatedInvoiceLineResponse(UUID studentId,String studentNumber,String studentName,
        String sourceInvoiceNumber,BigDecimal amount){}
    public record BankFeedImportRequest(@NotBlank @Size(max=100) String idempotencyKey,
        @NotBlank @Pattern(regexp="[A-Z]{3}") String currency,@NotBlank @Size(max=1000000) String csv){}
    public record Mt940ImportRequest(@NotBlank @Size(max=100) String idempotencyKey,
        @NotBlank @Pattern(regexp="[A-Z]{3}") String currency,@NotBlank @Size(max=500000) String statement){}
    public record BankFeedMatchRequest(@NotNull UUID studentId,@NotNull UUID invoiceId){}
    public record ReconciliationItemResponse(String externalReference,UUID studentId,String invoiceNumber,
                                             BigDecimal amount,ReconciliationItemStatus status,UUID paymentId,String message){}
    public record ReconciliationBatchResponse(UUID id,String idempotencyKey,String currency,LocalDateTime createdAt,
                                              List<ReconciliationItemResponse> items,
                                              List<ReconciliationImportSkipResponse> skippedRows){}
    public record ReconciliationImportSkipResponse(int rowNumber,String externalReference,String reason){}
    public record LedgerCurrencyBalance(String currency,BigDecimal balance){}
    public record GeneralLedgerReportLine(UUID accountId,String accountCode,String accountName,String accountType,
                                          String currency,BigDecimal debit,BigDecimal credit,BigDecimal balance){}
    public record GeneralLedgerReport(String reportType,LocalDate from,LocalDate to,
                                      List<GeneralLedgerReportLine> lines,BigDecimal totalDebit,
                                      BigDecimal totalCredit,boolean balanced){}
    public record InvoiceCurrencySummary(String currency,BigDecimal billedAmount,BigDecimal outstandingAmount,
                                         BigDecimal overdueAmount,long overdueCount){}
    public record DashboardSummaryResponse(long invoiceCount,long invoicesWithOutstandingBalance,
                                           List<LedgerCurrencyBalance> ledgerBalances,long reconciliationBatches,
                                           long matchedItems,long unappliedItems,long unmatchedItems,
                                           long pendingAdjustments,long pendingRefunds,
                                           List<InvoiceCurrencySummary> invoiceTotals){}
    public record PaymentTrendMonth(String month,String currency,BigDecimal amount,long receiptCount){}
    public record PaymentsReceivedTrend(List<PaymentTrendMonth> months){}
}
