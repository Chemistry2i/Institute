package com.server.TIMS.procurement.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.procurement.api.ProcurementPlanningDtos;
import com.server.TIMS.procurement.domain.ProcurementPlan;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrder;
import com.server.TIMS.procurement.domain.ProcurementSupplier;
import com.server.TIMS.procurement.domain.ProcurementSupplierInvoice;
import com.server.TIMS.procurement.domain.SupplierPayment;
import com.server.TIMS.procurement.domain.SupplierQuotation;
import com.server.TIMS.procurement.repository.ProcurementPlanRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderRepository;
import com.server.TIMS.procurement.repository.ProcurementRequisitionRepository;
import com.server.TIMS.procurement.repository.ProcurementSupplierInvoiceRepository;
import com.server.TIMS.procurement.repository.ProcurementSupplierRepository;
import com.server.TIMS.procurement.repository.SupplierPaymentRepository;
import com.server.TIMS.procurement.repository.SupplierQuotationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProcurementPlanningService {
    private final ProcurementPlanRepository plans;
    private final SupplierQuotationRepository quotations;
    private final SupplierPaymentRepository payments;
    private final ProcurementSupplierRepository suppliers;
    private final ProcurementRequisitionRepository requisitions;
    private final ProcurementSupplierInvoiceRepository supplierInvoices;
    private final ProcurementPurchaseOrderRepository purchaseOrders;
    private final AuditService audit;

    public ProcurementPlanningService(
            ProcurementPlanRepository plans,
            SupplierQuotationRepository quotations,
            SupplierPaymentRepository payments,
            ProcurementSupplierRepository suppliers,
            ProcurementRequisitionRepository requisitions,
            ProcurementSupplierInvoiceRepository supplierInvoices,
            ProcurementPurchaseOrderRepository purchaseOrders,
            AuditService audit) {
        this.plans = plans;
        this.quotations = quotations;
        this.payments = payments;
        this.suppliers = suppliers;
        this.requisitions = requisitions;
        this.supplierInvoices = supplierInvoices;
        this.purchaseOrders = purchaseOrders;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProcurementPlanningDtos.ProcurementPlanResponse> listProcurementPlans() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return plans.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(this::toProcurementPlanResponse).toList();
    }

    @Transactional
    public ProcurementPlanningDtos.ProcurementPlanResponse createProcurementPlan(
            ProcurementPlanningDtos.ProcurementPlanCreateRequest req) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String code = required(req.code()).toUpperCase(Locale.ROOT);
        if (plans.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("A procurement plan with this code already exists");
        }
        ProcurementPlan plan = new ProcurementPlan(
            code, required(req.title()), required(req.academicYear()), required(req.department()),
            req.estimatedValue(), required(req.currency()).toUpperCase(Locale.ROOT), actorId);
        plan.assignInstitutionId(institutionId);
        plans.save(plan);
        audit.record(actorId, "CREATE", "PROCUREMENT_PLAN", plan.getId().toString(),
            "Procurement plan " + code + " created");
        return toProcurementPlanResponse(plan);
    }

    @Transactional
    public ProcurementPlanningDtos.ProcurementPlanResponse approveProcurementPlan(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementPlan plan = plans.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Procurement plan not found"));
        plan.approve();
        plans.save(plan);
        audit.record(actorId, "APPROVE", "PROCUREMENT_PLAN", id.toString(),
            "Procurement plan " + plan.getCode() + " approved");
        return toProcurementPlanResponse(plan);
    }

    @Transactional(readOnly = true)
    public List<ProcurementPlanningDtos.SupplierQuotationResponse> listSupplierQuotations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return quotations.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .map(this::toSupplierQuotationResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcurementPlanningDtos.SupplierQuotationResponse> listSupplierQuotationsByRequisition(
            UUID requisitionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return quotations.findAllByInstitutionIdAndRequisitionIdOrderBySubmittedAtDesc(institutionId, requisitionId)
            .stream().map(this::toSupplierQuotationResponse).toList();
    }

    /**
     * Side-by-side quotation comparison for a requisition: quotations ranked by amount,
     * with the lowest marked and each premium over the lowest computed (same-currency rows).
     */
    @Transactional(readOnly = true)
    public ProcurementPlanningDtos.QuotationComparisonResponse compareQuotations(UUID requisitionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (requisitionId != null) {
            requisitions.findByIdAndInstitutionId(requisitionId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Procurement requisition not found"));
        }
        List<SupplierQuotation> rows = requisitionId != null
            ? quotations.findAllByInstitutionIdAndRequisitionIdOrderBySubmittedAtDesc(institutionId, requisitionId)
            : quotations.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId);
        List<SupplierQuotation> sorted = rows.stream()
            .sorted(java.util.Comparator.comparing(SupplierQuotation::getAmount,
                java.util.Comparator.nullsLast(java.math.BigDecimal::compareTo)))
            .toList();
        SupplierQuotation lowest = sorted.isEmpty() ? null : sorted.get(0);
        SupplierQuotation highest = sorted.isEmpty() ? null : sorted.get(sorted.size() - 1);
        boolean sameCurrency = lowest != null && highest != null
            && java.util.Objects.equals(lowest.getCurrency(), highest.getCurrency());
        java.math.BigDecimal savings = sameCurrency
            ? highest.getAmount().subtract(lowest.getAmount()) : null;
        List<ProcurementPlanningDtos.QuotationComparisonRow> comparison = new java.util.ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            SupplierQuotation q = sorted.get(i);
            boolean isLowest = i == 0;
            java.math.BigDecimal premium = (!isLowest && lowest != null
                && java.util.Objects.equals(q.getCurrency(), lowest.getCurrency()))
                ? q.getAmount().subtract(lowest.getAmount()) : null;
            comparison.add(new ProcurementPlanningDtos.QuotationComparisonRow(q.getId(), q.getSupplierId(),
                q.getQuotationReference(), q.getAmount(), q.getCurrency(), q.getValidityDate(), q.getStatus(),
                i + 1, isLowest, premium));
        }
        return new ProcurementPlanningDtos.QuotationComparisonResponse(requisitionId, sorted.size(),
            lowest != null ? lowest.getId() : null,
            lowest != null ? lowest.getAmount() : null,
            highest != null ? highest.getAmount() : null,
            lowest != null ? lowest.getCurrency() : null,
            savings, comparison);
    }

    @Transactional
    public ProcurementPlanningDtos.SupplierQuotationResponse createSupplierQuotation(
            ProcurementPlanningDtos.SupplierQuotationCreateRequest req) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementSupplier supplier = suppliers.findByIdAndInstitutionId(req.supplierId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
        if (req.requisitionId() != null) {
            requisitions.findByIdAndInstitutionId(req.requisitionId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Procurement requisition not found"));
        }
        SupplierQuotation quotation = new SupplierQuotation(
            supplier.getId(), req.requisitionId(), required(req.quotationReference()), req.amount(),
            required(req.currency()).toUpperCase(Locale.ROOT), req.validityDate());
        quotation.assignInstitutionId(institutionId);
        quotations.save(quotation);
        audit.record(actorId, "CREATE", "SUPPLIER_QUOTATION", quotation.getId().toString(),
            "Supplier quotation " + quotation.getQuotationReference() + " submitted by " + supplier.getName());
        return toSupplierQuotationResponse(quotation);
    }

    @Transactional
    public ProcurementPlanningDtos.SupplierQuotationResponse acceptSupplierQuotation(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        SupplierQuotation quotation = quotations.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier quotation not found"));
        quotation.accept();
        quotations.save(quotation);
        audit.record(actorId, "ACCEPT", "SUPPLIER_QUOTATION", id.toString(),
            "Supplier quotation " + quotation.getQuotationReference() + " accepted");
        return toSupplierQuotationResponse(quotation);
    }

    @Transactional
    public ProcurementPlanningDtos.SupplierQuotationResponse rejectSupplierQuotation(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        SupplierQuotation quotation = quotations.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier quotation not found"));
        quotation.reject();
        quotations.save(quotation);
        audit.record(actorId, "REJECT", "SUPPLIER_QUOTATION", id.toString(),
            "Supplier quotation " + quotation.getQuotationReference() + " rejected");
        return toSupplierQuotationResponse(quotation);
    }

    @Transactional(readOnly = true)
    public List<ProcurementPlanningDtos.SupplierPaymentResponse> listSupplierPayments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return payments.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(this::toSupplierPaymentResponse).toList();
    }

    @Transactional
    public ProcurementPlanningDtos.SupplierPaymentResponse createSupplierPayment(
            ProcurementPlanningDtos.SupplierPaymentCreateRequest req) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementSupplierInvoice invoice = supplierInvoices
            .findByIdAndInstitutionId(req.supplierInvoiceId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier invoice not found"));
        UUID purchaseOrderId = req.purchaseOrderId() != null ? req.purchaseOrderId() : invoice.getPurchaseOrderId();
        ProcurementPurchaseOrder purchaseOrder = purchaseOrders.findByIdAndInstitutionId(purchaseOrderId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Purchase order not found"));
        String currency = required(req.currency()).toUpperCase(Locale.ROOT);
        if (!currency.equalsIgnoreCase(invoice.getCurrency())) {
            throw new IllegalArgumentException("Supplier payment currency must match the supplier invoice");
        }
        SupplierPayment payment = new SupplierPayment(
            invoice.getId(), purchaseOrder.getId(), req.amountPaid(), currency, req.paymentDate(),
            required(req.paymentReference()), actorId);
        payment.assignInstitutionId(institutionId);
        payments.save(payment);
        audit.record(actorId, "CREATE", "SUPPLIER_PAYMENT", payment.getId().toString(),
            "Supplier payment " + payment.getPaymentReference() + " recorded for invoice "
                + invoice.getInvoiceNumber());
        return toSupplierPaymentResponse(payment);
    }

    @Transactional
    public ProcurementPlanningDtos.SupplierPaymentResponse markSupplierPaymentPaid(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        SupplierPayment payment = payments.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier payment not found"));
        payment.markPaid();
        payments.save(payment);
        audit.record(actorId, "PAY", "SUPPLIER_PAYMENT", id.toString(),
            "Supplier payment " + payment.getPaymentReference() + " marked paid");
        return toSupplierPaymentResponse(payment);
    }

    private ProcurementPlanningDtos.ProcurementPlanResponse toProcurementPlanResponse(ProcurementPlan plan) {
        return new ProcurementPlanningDtos.ProcurementPlanResponse(
            plan.getId(), plan.getCode(), plan.getTitle(), plan.getAcademicYear(), plan.getDepartment(),
            plan.getEstimatedValue(), plan.getCurrency(), plan.getStatus(), plan.getPreparedBy(),
            plan.getCreatedAt());
    }

    private ProcurementPlanningDtos.SupplierQuotationResponse toSupplierQuotationResponse(SupplierQuotation row) {
        return new ProcurementPlanningDtos.SupplierQuotationResponse(
            row.getId(), row.getSupplierId(), row.getRequisitionId(), row.getQuotationReference(),
            row.getAmount(), row.getCurrency(), row.getValidityDate(), row.getStatus(), row.getSubmittedAt(),
            row.getCreatedAt());
    }

    private ProcurementPlanningDtos.SupplierPaymentResponse toSupplierPaymentResponse(SupplierPayment row) {
        return new ProcurementPlanningDtos.SupplierPaymentResponse(
            row.getId(), row.getSupplierInvoiceId(), row.getPurchaseOrderId(), row.getAmountPaid(),
            row.getCurrency(), row.getPaymentDate(), row.getPaymentReference(), row.getPaidBy(), row.getStatus(),
            row.getCreatedAt());
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }

    private String required(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Required value is missing");
        return value.trim();
    }
}
