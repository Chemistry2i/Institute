package com.server.TIMS.finance.api;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.application.AcademicUnitService;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.institution.api.InstitutionDtos;
import com.server.TIMS.institution.application.InstitutionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/finance")
public class FinanceController {
    private final FinanceService service;
    private final AcademicUnitService academicUnitService;
    private final InstitutionService institutionService;
    public FinanceController(FinanceService service, AcademicUnitService academicUnitService, InstitutionService institutionService) {
        this.service=service;
        this.academicUnitService=academicUnitService;
        this.institutionService=institutionService;
    }

    @GetMapping("/fee-schedules") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.FeeScheduleResponse> feeSchedules(){return service.feeSchedules();}
    @GetMapping("/dashboard-summary") @PreAuthorize("hasAuthority('finance:read')")
    public FinanceDtos.DashboardSummaryResponse dashboardSummary(
        @RequestParam(defaultValue="false") boolean includeInvoiceTotals) {
        return service.dashboardSummary(includeInvoiceTotals);
    }
    @GetMapping("/payments-received-trend") @PreAuthorize("hasAuthority('finance:read')")
    public FinanceDtos.PaymentsReceivedTrend paymentsReceivedTrend(){return service.paymentsReceivedTrend();}
    @GetMapping("/general-ledger/{reportType}") @PreAuthorize("hasAuthority('finance:read')")
    public FinanceDtos.GeneralLedgerReport generalLedgerReport(@PathVariable String reportType,
        @RequestParam(required=false) java.time.LocalDate from,
        @RequestParam(required=false) java.time.LocalDate to) {
        return service.generalLedgerReport(reportType.toUpperCase(java.util.Locale.ROOT), from, to);
    }
    @GetMapping("/academic-periods") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.AcademicPeriodLookupResponse> academicPeriods(){return service.academicPeriodLookups();}
    @GetMapping("/programmes") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.ProgrammeLookupResponse> programmes(){return service.programmeLookups();}
    @GetMapping("/academic-units") @PreAuthorize("hasAuthority('finance:read')")
    public List<AcademicDtos.AcademicUnitResponse> academicUnits(){return academicUnitService.list(null);}
    @GetMapping("/campuses") @PreAuthorize("hasAuthority('finance:read')")
    public List<InstitutionDtos.CampusResponse> campuses(){return institutionService.campuses();}
    @PostMapping("/fee-schedules") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.FeeScheduleResponse createFeeSchedule(@Valid @RequestBody FinanceDtos.FeeScheduleRequest request){return service.createFeeSchedule(request);}
    @GetMapping("/fee-dimensions/academic-years") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.AcademicYearLookupResponse> academicYears(){return service.academicYearLookups();}
    @GetMapping("/fee-dimensions/semesters") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.SemesterLookupResponse> semesters(@RequestParam(required=false) UUID academicYearId){return service.semesterLookups(academicYearId);}
    @GetMapping("/fee-dimensions/programme-versions") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.ProgrammeVersionLookupResponse> programmeVersions(@RequestParam(required=false) UUID programmeId){return service.programmeVersionLookups(programmeId);}
    @GetMapping("/invoices") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.InvoiceResponse> invoices(@RequestParam(required=false) UUID studentId){return service.invoices(studentId);}
    @GetMapping("/students/search") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.StudentLookupResponse> searchStudents(@RequestParam String query){return service.searchStudents(query);}
    @PostMapping("/invoices") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.InvoiceResponse createInvoice(@Valid @RequestBody FinanceDtos.CreateInvoiceRequest request){return service.createInvoice(request);}
    @PostMapping("/invoices/{id}/post") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.InvoiceResponse postInvoice(@PathVariable UUID id){return service.postInvoice(id);}
    @GetMapping("/payments") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.PaymentResponse> allPayments(){return service.payments();}
    @GetMapping("/allocations") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.PaymentAllocationResponse> allocations(){return service.allocations();}
    @GetMapping("/reconciliation/batches") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.ReconciliationBatchResponse> reconciliationBatches(){return service.reconciliationBatches();}
    @GetMapping("/students/{studentId}/payments") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.PaymentResponse> payments(@PathVariable UUID studentId){return service.payments(studentId);}
    @PostMapping("/payments") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.PaymentResponse recordPayment(@Valid @RequestBody FinanceDtos.PaymentRequest request){return service.recordPayment(request);}
    @PostMapping("/fx-settlements") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.FxSettlementResponse settleFx(@Valid @RequestBody FinanceDtos.FxSettlementRequest request) {
        return service.settleFx(request);
    }
    @GetMapping("/fx-settlements") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.FxSettlementResponse> fxSettlements() {
        return service.fxSettlements();
    }
    @GetMapping("/sponsor-consolidated-invoices") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.SponsorConsolidatedInvoiceResponse> sponsorConsolidatedInvoices() {
        return service.sponsorConsolidatedInvoices();
    }
    @PostMapping("/sponsorships/{sponsorshipId}/consolidated-invoices")
    @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.SponsorConsolidatedInvoiceResponse createSponsorConsolidatedInvoice(
        @PathVariable UUID sponsorshipId,
        @Valid @RequestBody FinanceDtos.SponsorConsolidatedInvoiceRequest request) {
        return service.createSponsorConsolidatedInvoice(sponsorshipId, request);
    }
    @PostMapping("/payments/{id}/allocations") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.PaymentResponse allocate(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.AllocationRequest request){return service.allocatePayment(id,request);}
    @PostMapping("/payments/{id}/reversal") @PreAuthorize("hasAuthority('finance:approve')")
    public FinanceDtos.LedgerEntryResponse reversePayment(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.PaymentReversalRequest request){return service.reversePayment(id,request);}
    @GetMapping("/students/{studentId}/statement") @PreAuthorize("hasAuthority('finance:read')")
    public FinanceDtos.AccountStatement statement(@PathVariable UUID studentId,@RequestParam String currency){return service.statement(studentId,currency);}
    @PostMapping("/adjustments") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.AdjustmentResponse adjustment(@Valid @RequestBody FinanceDtos.AdjustmentRequest request){return service.postAdjustment(request);}
    @GetMapping("/adjustments/pending") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.AdjustmentResponse> pendingAdjustments(){return service.pendingAdjustments();}
    @GetMapping("/adjustments") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.AdjustmentResponse> adjustments(){return service.adjustments();}
    @PostMapping("/adjustments/{id}/decision") @PreAuthorize("hasAnyAuthority('finance:approve','approval:act')")
    public FinanceDtos.AdjustmentResponse decideAdjustment(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.AdjustmentDecision decision){return service.decideAdjustment(id,decision);}
    @PostMapping("/refunds") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.RefundResponse requestRefund(@Valid @RequestBody FinanceDtos.RefundRequestDto request){return service.requestRefund(request);}
    @GetMapping("/refunds/pending") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.RefundResponse> pendingRefunds(){return service.pendingRefunds();}
    @GetMapping("/refunds") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.RefundResponse> refunds(){return service.refunds();}
    @PostMapping("/refunds/{id}/decision") @PreAuthorize("hasAnyAuthority('finance:approve','approval:act')")
    public FinanceDtos.RefundResponse decideRefund(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.RefundDecision decision){return service.decideRefund(id,decision);}
    @PostMapping("/refunds/{id}/payout") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.RefundResponse recordRefundPayout(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.RefundPayoutRequest request){return service.recordRefundPayout(id,request);}
    @GetMapping("/refunds/{id}/transactions") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.RefundTransactionResponse> refundTransactions(@PathVariable UUID id){return service.refundTransactions(id);}
    @GetMapping("/sponsorship-allocations") @PreAuthorize("hasAuthority('finance:read')")
    public List<FinanceDtos.SponsorshipAllocationResponse> sponsorshipAllocations(@RequestParam(required=false) UUID sponsorshipId){return service.sponsorshipAllocations(sponsorshipId);}
    @PostMapping("/sponsorship-allocations/{id}/disburse") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.SponsorshipAllocationResponse recordSponsorshipDisbursement(@PathVariable UUID id,@Valid @RequestBody FinanceDtos.SponsorshipDisbursementRequest request){return service.recordSponsorshipDisbursement(id,request);}
    @PostMapping("/reconciliation/import") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.ReconciliationBatchResponse importReconciliation(@Valid @RequestBody FinanceDtos.ReconciliationImportRequest request){return service.importReconciliation(request);}
    @PostMapping("/reconciliation/bank-feed/import") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.ReconciliationBatchResponse importBankFeed(
        @Valid @RequestBody FinanceDtos.BankFeedImportRequest request) {
        return service.importBankFeed(request);
    }
    @PostMapping("/reconciliation/bank-feed/mt940")
    @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.ReconciliationBatchResponse importMt940(
        @Valid @RequestBody FinanceDtos.Mt940ImportRequest request) {
        return service.importMt940(request);
    }
    @PostMapping("/reconciliation/bank-feed/items/{itemId}/match") @PreAuthorize("hasAuthority('finance:write')")
    public FinanceDtos.ReconciliationBatchResponse matchBankFeedItem(@PathVariable UUID itemId,
        @Valid @RequestBody FinanceDtos.BankFeedMatchRequest request) {
        return service.matchBankFeedItem(itemId, request);
    }
}
