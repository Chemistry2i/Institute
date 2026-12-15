package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.application.ProcurementPlanningService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/procurement")
public class ProcurementPlanningController {
    private final ProcurementPlanningService service;

    public ProcurementPlanningController(ProcurementPlanningService service) {
        this.service = service;
    }

    @GetMapping("/plans")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementPlanningDtos.ProcurementPlanResponse> procurementPlans() {
        return service.listProcurementPlans();
    }

    @PostMapping("/plans")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementPlanningDtos.ProcurementPlanResponse createProcurementPlan(
            @Valid @RequestBody ProcurementPlanningDtos.ProcurementPlanCreateRequest req) {
        return service.createProcurementPlan(req);
    }

    @PostMapping("/plans/{id}/approve")
    @PreAuthorize("hasAuthority('procurement:approve')")
    public ProcurementPlanningDtos.ProcurementPlanResponse approveProcurementPlan(@PathVariable UUID id) {
        return service.approveProcurementPlan(id);
    }

    @GetMapping("/quotations")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementPlanningDtos.SupplierQuotationResponse> supplierQuotations(
            @RequestParam(required = false) UUID requisitionId) {
        if (requisitionId != null) return service.listSupplierQuotationsByRequisition(requisitionId);
        return service.listSupplierQuotations();
    }

    @GetMapping("/quotations/compare")
    @PreAuthorize("hasAuthority('procurement:read')")
    public ProcurementPlanningDtos.QuotationComparisonResponse compareQuotations(
            @RequestParam(required = false) UUID requisitionId) {
        return service.compareQuotations(requisitionId);
    }

    @PostMapping("/quotations")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementPlanningDtos.SupplierQuotationResponse createSupplierQuotation(
            @Valid @RequestBody ProcurementPlanningDtos.SupplierQuotationCreateRequest req) {
        return service.createSupplierQuotation(req);
    }

    @PostMapping("/quotations/{id}/accept")
    @PreAuthorize("hasAuthority('procurement:approve')")
    public ProcurementPlanningDtos.SupplierQuotationResponse acceptSupplierQuotation(@PathVariable UUID id) {
        return service.acceptSupplierQuotation(id);
    }

    @PostMapping("/quotations/{id}/reject")
    @PreAuthorize("hasAuthority('procurement:approve')")
    public ProcurementPlanningDtos.SupplierQuotationResponse rejectSupplierQuotation(@PathVariable UUID id) {
        return service.rejectSupplierQuotation(id);
    }

    @GetMapping("/supplier-payments")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementPlanningDtos.SupplierPaymentResponse> supplierPayments() {
        return service.listSupplierPayments();
    }

    @PostMapping("/supplier-payments")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementPlanningDtos.SupplierPaymentResponse createSupplierPayment(
            @Valid @RequestBody ProcurementPlanningDtos.SupplierPaymentCreateRequest req) {
        return service.createSupplierPayment(req);
    }

    @PostMapping("/supplier-payments/{id}/pay")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementPlanningDtos.SupplierPaymentResponse markSupplierPaymentPaid(@PathVariable UUID id) {
        return service.markSupplierPaymentPaid(id);
    }
}
