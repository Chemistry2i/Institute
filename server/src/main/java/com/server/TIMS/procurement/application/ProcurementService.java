package com.server.TIMS.procurement.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institutionalops.domain.InstitutionalBudget;
import com.server.TIMS.institutionalops.repository.InstitutionalBudgetRepository;
import com.server.TIMS.institution.domain.Campus;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.procurement.api.ProcurementDtos;
import com.server.TIMS.procurement.domain.ProcurementAsset;
import com.server.TIMS.procurement.domain.ProcurementInventoryItem;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrder;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrderLine;
import com.server.TIMS.procurement.domain.ProcurementGoodsReceipt;
import com.server.TIMS.procurement.domain.ProcurementGoodsReceiptLine;
import com.server.TIMS.procurement.domain.ProcurementRequisition;
import com.server.TIMS.procurement.domain.ProcurementRequisitionLine;
import com.server.TIMS.procurement.domain.ProcurementStockMovement;
import com.server.TIMS.procurement.domain.ProcurementSupplier;
import com.server.TIMS.procurement.repository.ProcurementAssetRepository;
import com.server.TIMS.procurement.repository.ProcurementInventoryItemRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderLineRepository;
import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptRepository;
import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptLineRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderRepository;
import com.server.TIMS.procurement.repository.ProcurementRequisitionLineRepository;
import com.server.TIMS.procurement.repository.ProcurementRequisitionRepository;
import com.server.TIMS.procurement.repository.ProcurementStockMovementRepository;
import com.server.TIMS.procurement.repository.ProcurementSupplierRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProcurementService {
    private final ProcurementSupplierRepository suppliers;
    private final ProcurementRequisitionRepository requisitions;
    private final ProcurementRequisitionLineRepository requisitionLines;
    private final ProcurementPurchaseOrderRepository purchaseOrders;
    private final ProcurementPurchaseOrderLineRepository purchaseOrderLines;
    private final ProcurementInventoryItemRepository inventoryItems;
    private final ProcurementStockMovementRepository stockMovements;
    private final ProcurementAssetRepository assets;
    private final ProcurementGoodsReceiptRepository goodsReceipts;
    private final ProcurementGoodsReceiptLineRepository goodsReceiptLines;
    private final AcademicUnitRepository academicUnits;
    private final CampusRepository campuses;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository accounts;
    private final InstitutionRepository institutions;
    private final AuditService audit;
    private final InstitutionalBudgetRepository budgets;

    public ProcurementService(ProcurementSupplierRepository suppliers,
                              ProcurementRequisitionRepository requisitions,
                              ProcurementRequisitionLineRepository requisitionLines,
                              ProcurementPurchaseOrderRepository purchaseOrders,
                              ProcurementPurchaseOrderLineRepository purchaseOrderLines,
                              ProcurementInventoryItemRepository inventoryItems,
                              ProcurementStockMovementRepository stockMovements,
                              ProcurementAssetRepository assets, AcademicUnitRepository academicUnits,
                              CampusRepository campuses, StaffProfileRepository staffProfiles,
                              UserAccountRepository accounts, InstitutionRepository institutions,
                              ProcurementGoodsReceiptRepository goodsReceipts,
                              ProcurementGoodsReceiptLineRepository goodsReceiptLines, AuditService audit,
                              InstitutionalBudgetRepository budgets) {
        this.suppliers = suppliers;
        this.requisitions = requisitions;
        this.requisitionLines = requisitionLines;
        this.purchaseOrders = purchaseOrders;
        this.purchaseOrderLines = purchaseOrderLines;
        this.inventoryItems = inventoryItems;
        this.stockMovements = stockMovements;
        this.assets = assets;
        this.goodsReceipts = goodsReceipts;
        this.goodsReceiptLines = goodsReceiptLines;
        this.academicUnits = academicUnits;
        this.campuses = campuses;
        this.staffProfiles = staffProfiles;
        this.accounts = accounts;
        this.institutions = institutions;
        this.audit = audit;
        this.budgets = budgets;
    }

    @Transactional(readOnly = true)
    public ProcurementDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<ProcurementSupplier> supplierRows = suppliers.findAllByInstitutionIdOrderByNameAsc(institutionId);
        List<ProcurementRequisition> requisitionRows =
            requisitions.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        List<ProcurementPurchaseOrder> orderRows =
            purchaseOrders.findAllByInstitutionIdOrderByOrderedAtDesc(institutionId);
        List<ProcurementInventoryItem> inventoryRows = inventoryItems.findAllByInstitutionIdOrderByNameAsc(institutionId);
        List<ProcurementAsset> assetRows = assets.findAllByInstitutionIdOrderByAssetTagAsc(institutionId);
        return new ProcurementDtos.OverviewResponse(
            supplierRows.stream().filter(row -> row.getStatus() == ProcurementSupplier.Status.ACTIVE).count(),
            supplierRows.stream().filter(row -> row.getStatus() == ProcurementSupplier.Status.PENDING_REVIEW).count(),
            requisitionRows.stream().filter(row -> row.getStatus() == ProcurementRequisition.Status.DRAFT
                || row.getStatus() == ProcurementRequisition.Status.SUBMITTED).count(),
            requisitionRows.stream().filter(row -> row.getStatus() == ProcurementRequisition.Status.APPROVED).count(),
            orderRows.stream().filter(row -> row.getStatus() == ProcurementPurchaseOrder.Status.ORDERED
                || row.getStatus() == ProcurementPurchaseOrder.Status.PARTIALLY_RECEIVED).count(),
            inventoryRows.stream().filter(row -> row.isActive()
                && row.getQuantityOnHand().compareTo(row.getReorderLevel()) <= 0).count(),
            inventoryRows.stream().filter(ProcurementInventoryItem::isActive).count(),
            assetRows.stream().filter(row -> row.getStatus() != ProcurementAsset.Status.DISPOSED).count(),
            assetRows.stream().filter(row -> row.getStatus() == ProcurementAsset.Status.UNDER_REPAIR).count());
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.SupplierResponse> suppliers() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return suppliers.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .map(this::supplierResponse).toList();
    }

    @Transactional
    public ProcurementDtos.SupplierResponse createSupplier(ProcurementDtos.SupplierRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String name = required(request.name());
        if (suppliers.existsByInstitutionIdAndNameIgnoreCase(institutionId, name)) {
            throw new IllegalArgumentException("A supplier with this name already exists");
        }
        ProcurementSupplier supplier = new ProcurementSupplier(name, clean(request.registrationNumber()),
            clean(request.taxNumber()), required(request.contactName()), required(request.email()).toLowerCase(),
            required(request.phone()), required(request.address()), request.complianceExpiresOn(),
            cleanOrEmpty(request.notes()));
        supplier.assignInstitutionId(institutionId);
        suppliers.save(supplier);
        audit.record(actorId(), "CREATE", "PROCUREMENT_SUPPLIER", supplier.getId().toString(),
            "Supplier " + supplier.getName() + " registered for review");
        return supplierResponse(supplier);
    }

    @Transactional
    public ProcurementDtos.SupplierResponse updateSupplier(UUID supplierId, ProcurementDtos.SupplierRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementSupplier supplier = suppliers.findByIdAndInstitutionIdForUpdate(supplierId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
        String name = required(request.name());
        if (!supplier.getName().equalsIgnoreCase(name)
            && suppliers.existsByInstitutionIdAndNameIgnoreCase(institutionId, name)) {
            throw new IllegalArgumentException("A supplier with this name already exists");
        }
        supplier.update(name, clean(request.registrationNumber()), clean(request.taxNumber()),
            required(request.contactName()), required(request.email()).toLowerCase(), required(request.phone()),
            required(request.address()), request.complianceExpiresOn(), cleanOrEmpty(request.notes()));
        audit.record(actorId(), "UPDATE", "PROCUREMENT_SUPPLIER", supplierId.toString(), "Supplier details updated");
        return supplierResponse(supplier);
    }

    @Transactional
    public ProcurementDtos.SupplierResponse changeSupplierStatus(
        UUID supplierId, ProcurementDtos.SupplierStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementSupplier supplier = suppliers.findByIdAndInstitutionIdForUpdate(supplierId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));
        if (request.status() == ProcurementSupplier.Status.ACTIVE && supplier.getComplianceExpiresOn() != null
            && supplier.getComplianceExpiresOn().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expired supplier compliance must be renewed before activation");
        }
        ProcurementSupplier.Status previous = supplier.getStatus();
        supplier.setStatus(request.status());
        audit.record(actorId(), "STATUS_CHANGE", "PROCUREMENT_SUPPLIER", supplierId.toString(),
            "Supplier status changed from " + previous + " to " + request.status());
        return supplierResponse(supplier);
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.RequisitionResponse> requisitions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return requisitions.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(row -> requisitionResponse(row, institutionId)).toList();
    }

    @Transactional
    public ProcurementDtos.RequisitionResponse createRequisition(ProcurementDtos.RequisitionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireDepartment(request.departmentId(), institutionId);
        requireActiveStaff(actorId, institutionId);
        validateNeededBy(request.neededBy());
        ProcurementRequisition requisition = new ProcurementRequisition(
            "REQ-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
            request.departmentId(), actorId, required(request.purpose()), request.neededBy());
        requisition.assignInstitutionId(institutionId);
        requisitions.save(requisition);
        saveRequisitionLines(requisition, request.lines(), institutionId);
        audit.record(actorId, "CREATE", "PROCUREMENT_REQUISITION", requisition.getId().toString(),
            "Requisition " + requisition.getRequisitionNumber() + " created as draft");
        return requisitionResponse(requisition, institutionId);
    }

    @Transactional
    public ProcurementDtos.RequisitionResponse updateRequisition(
        UUID requisitionId, ProcurementDtos.RequisitionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementRequisition requisition = requisitions.findByIdAndInstitutionIdForUpdate(requisitionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Requisition not found"));
        if (!requisition.getRequestedBy().equals(actorId)) {
            throw new IllegalArgumentException("Only the requisition requester can edit this draft");
        }
        if (!requisition.getDepartmentId().equals(request.departmentId())) {
            throw new IllegalArgumentException("A requisition cannot be moved to another department");
        }
        validateNeededBy(request.neededBy());
        requisition.update(required(request.purpose()), request.neededBy());
        requisitionLines.deleteAllByInstitutionIdAndRequisitionId(institutionId, requisitionId);
        saveRequisitionLines(requisition, request.lines(), institutionId);
        audit.record(actorId, "UPDATE", "PROCUREMENT_REQUISITION", requisitionId.toString(),
            "Draft requisition updated");
        return requisitionResponse(requisition, institutionId);
    }

    @Transactional
    public ProcurementDtos.RequisitionResponse submitRequisition(UUID requisitionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementRequisition requisition = requisitions.findByIdAndInstitutionIdForUpdate(requisitionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Requisition not found"));
        if (!requisition.getRequestedBy().equals(actorId)) {
            throw new IllegalArgumentException("Only the requisition requester can submit this request");
        }
        if (requisitionLines.findAllByInstitutionIdAndRequisitionIdOrderByLineNumberAsc(
            institutionId, requisitionId).isEmpty()) {
            throw new IllegalArgumentException("A requisition must contain at least one line");
        }
        requisition.submit();
        audit.record(actorId, "SUBMIT", "PROCUREMENT_REQUISITION", requisitionId.toString(),
            "Requisition submitted for approval");
        if (approvalEngine != null) {
            approvalEngine.submitIfConfigured("PROCUREMENT_REQUISITION", "PROCUREMENT_REQUISITION",
                requisitionId.toString(), null, "Requisition " + requisition.getRequisitionNumber(),
                requisition.getPurpose());
        }
        return requisitionResponse(requisition, institutionId);
    }

    private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setApprovalEngine(com.server.TIMS.governance.application.ApprovalEngineService approvalEngine) {
        this.approvalEngine = approvalEngine;
    }

    @Transactional
    public ProcurementDtos.RequisitionResponse decideRequisition(
        UUID requisitionId, ProcurementDtos.RequisitionDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementRequisition requisition = requisitions.findByIdAndInstitutionIdForUpdate(requisitionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Requisition not found"));
        if (requisition.getRequestedBy().equals(actorId)) {
            throw new IllegalArgumentException("A requester cannot approve or reject their own requisition");
        }
        if (approvalEngine != null) {
            var progress = approvalEngine.advanceConfiguredWorkflow(
                "PROCUREMENT_REQUISITION", "PROCUREMENT_REQUISITION", requisitionId,
                request.approved() ? "APPROVE" : "REJECT", cleanOrEmpty(request.note()));
            if (progress.isPresent()) {
                if ("PENDING".equals(progress.get().status())) {
                    return requisitionResponse(requisition, institutionId);
                }
                if (request.approved() != "APPROVED".equals(progress.get().status())) {
                    throw new IllegalArgumentException("Decision does not match the completed approval workflow");
                }
            } else {
                requireDecisionAuthority("procurement:approve");
            }
        } else {
            requireDecisionAuthority("procurement:approve");
        }
        if (request.approved()) {
            UUID budgetId = request.budgetId();
            if (budgetId == null) throw new IllegalArgumentException("An approved requisition must be encumbered against a budget");
            InstitutionalBudget budget = budgets.findByIdAndInstitutionIdForUpdate(budgetId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Institutional budget not found"));
            AcademicUnit department = academicUnits.findByIdAndInstitutionId(requisition.getDepartmentId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Requisition department not found"));
            if (!budget.getUnitOrDepartment().equalsIgnoreCase(department.getName())) {
                throw new IllegalArgumentException("The selected budget is not allocated to the requisition department");
            }
            if (!"ACTIVE".equalsIgnoreCase(budget.getStatus()) && !"APPROVED".equalsIgnoreCase(budget.getStatus())) {
                throw new IllegalArgumentException("The selected budget must be approved before it can be encumbered");
            }
            if (!budget.getCurrency().equalsIgnoreCase(currentInstitution(institutionId).getCurrency())) {
                throw new IllegalArgumentException("Budget currency must match the institutional currency");
            }
            BigDecimal estimate = estimatedRequisitionCost(requisitionId, institutionId);
            budget.reserve(estimate);
            requisition.assignBudget(budgetId);
        }
        requisition.decide(actorId, request.approved(), cleanOrEmpty(request.note()));
        audit.record(actorId, request.approved() ? "APPROVE" : "REJECT",
            "PROCUREMENT_REQUISITION", requisitionId.toString(),
            "Requisition decision recorded: " + request.approved());
        return requisitionResponse(requisition, institutionId);
    }

    private void requireDecisionAuthority(String authority) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities().stream()
            .noneMatch(granted -> authority.equals(granted.getAuthority()))) {
            throw new org.springframework.security.access.AccessDeniedException(
                "The configured approval workflow is unavailable and a module approver authority is required");
        }
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.PurchaseOrderResponse> purchaseOrders() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return purchaseOrders.findAllByInstitutionIdOrderByOrderedAtDesc(institutionId).stream()
            .map(row -> purchaseOrderResponse(row, institutionId)).toList();
    }

    @Transactional
    public ProcurementDtos.PurchaseOrderResponse createPurchaseOrder(
        UUID requisitionId, ProcurementDtos.PurchaseOrderRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementRequisition requisition = requisitions.findByIdAndInstitutionIdForUpdate(requisitionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Requisition not found"));
        if (requisition.getStatus() != ProcurementRequisition.Status.APPROVED) {
            throw new IllegalArgumentException("Only approved requisitions can be converted to purchase orders");
        }
        ProcurementSupplier supplier = suppliers.findByIdAndInstitutionIdForUpdate(request.supplierId(), institutionId)
            .filter(row -> row.getStatus() == ProcurementSupplier.Status.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("An active supplier is required"));
        if (supplier.getComplianceExpiresOn() != null && supplier.getComplianceExpiresOn().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Supplier compliance has expired");
        }
        if (request.expectedOn() != null && request.expectedOn().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expected delivery date cannot be in the past");
        }
        if (purchaseOrders.findByInstitutionIdAndRequisitionId(institutionId, requisitionId).isPresent()) {
            throw new IllegalArgumentException("A purchase order already exists for this requisition");
        }
        List<ProcurementRequisitionLine> requestLines =
            requisitionLines.findAllByInstitutionIdAndRequisitionIdOrderByLineNumberAsc(institutionId, requisitionId);
        if (requestLines.isEmpty()) throw new IllegalStateException("Approved requisition has no lines");
        if (request.lines().size() != requestLines.size()) {
            throw new IllegalArgumentException("A quoted unit price is required for every requisition line");
        }
        Map<UUID, ProcurementDtos.PurchaseOrderLineRequest> quotedLines = request.lines().stream()
            .collect(Collectors.toMap(ProcurementDtos.PurchaseOrderLineRequest::requisitionLineId,
                Function.identity(), (first, duplicate) -> {
                    throw new IllegalArgumentException("Each requisition line can be priced only once");
                }));
        if (!quotedLines.keySet().equals(requestLines.stream().map(ProcurementRequisitionLine::getId)
            .collect(Collectors.toSet()))) {
            throw new IllegalArgumentException("Purchase order prices must reference every requisition line");
        }
        String orderNumber = "PO-" + Year.now().getValue() + "-"
            + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ProcurementPurchaseOrder order = new ProcurementPurchaseOrder(orderNumber, requisitionId, supplier.getId(),
            actorId, currentInstitution(institutionId).getCurrency(), request.expectedOn(), cleanOrEmpty(request.notes()));
        order.assignInstitutionId(institutionId);
        purchaseOrders.save(order);
        List<ProcurementPurchaseOrderLine> rows = new ArrayList<>();
        for (ProcurementRequisitionLine line : requestLines) {
            BigDecimal quotedUnitCost = quotedLines.get(line.getId()).unitCost();
            rows.add(new ProcurementPurchaseOrderLine(order.getId(), line.getLineNumber(), line.getId(),
                line.getInventoryItemId(), line.getItemDescription(), line.getQuantity(), line.getUnitOfMeasure(),
                quotedUnitCost));
        }
        rows.forEach(row -> row.assignInstitutionId(institutionId));
        purchaseOrderLines.saveAll(rows);
        requisition.markOrdered();
        BigDecimal orderTotal = rows.stream()
            .map(line -> line.getQuantity().multiply(line.getUnitCost()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (requisition.getBudgetId() == null) {
            throw new IllegalArgumentException("The approved requisition has no budget encumbrance");
        }
        InstitutionalBudget budget = budgets.findByIdAndInstitutionIdForUpdate(
            requisition.getBudgetId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Encumbered budget not found"));
        BigDecimal reservedEstimate = estimatedRequisitionCost(requisitionId, institutionId);
        budget.settleEncumbrance(reservedEstimate, orderTotal);
        audit.record(actorId, "CREATE", "PROCUREMENT_PURCHASE_ORDER", order.getId().toString(),
            "Purchase order " + orderNumber + " issued to " + supplier.getName() + " for "
                + order.getCurrency() + " " + orderTotal);
        return purchaseOrderResponse(order, institutionId);
    }

    private BigDecimal estimatedRequisitionCost(UUID requisitionId, UUID institutionId) {
        return requisitionLines.findAllByInstitutionIdAndRequisitionIdOrderByLineNumberAsc(institutionId, requisitionId)
            .stream().map(line -> line.getQuantity().multiply(line.getEstimatedUnitCost()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public ProcurementDtos.PurchaseOrderResponse receivePurchaseOrder(
        UUID orderId, ProcurementDtos.ReceiptRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementPurchaseOrder order = purchaseOrders.findByIdAndInstitutionIdForUpdate(orderId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Purchase order not found"));
        if (order.getStatus() == ProcurementPurchaseOrder.Status.CANCELLED
            || order.getStatus() == ProcurementPurchaseOrder.Status.RECEIVED) {
            throw new IllegalArgumentException("This purchase order cannot receive additional goods");
        }
        List<ProcurementPurchaseOrderLine> lines =
            purchaseOrderLines.findAllByInstitutionIdAndPurchaseOrderIdOrderByLineNumberAsc(institutionId, orderId);
        ProcurementGoodsReceipt goodsReceipt = new ProcurementGoodsReceipt(orderId, actorId);
        goodsReceipt.assignInstitutionId(institutionId);
        goodsReceipt = goodsReceipts.save(goodsReceipt);
        List<ProcurementGoodsReceiptLine> receiptLines = new ArrayList<>();
        Map<UUID, ProcurementPurchaseOrderLine> lineById =
            lines.stream().collect(Collectors.toMap(ProcurementPurchaseOrderLine::getId, Function.identity()));
        Set<UUID> receivedLineIds = new HashSet<>();
        for (ProcurementDtos.ReceiptLineRequest receipt : request.lines()) {
            if (!receivedLineIds.add(receipt.orderLineId())) {
                throw new IllegalArgumentException("Each purchase order line can appear only once per receipt");
            }
            ProcurementPurchaseOrderLine line = lineById.get(receipt.orderLineId());
            if (line == null) throw new IllegalArgumentException("Purchase order line not found");
            line.receive(receipt.quantity());
            ProcurementGoodsReceiptLine receiptLine = new ProcurementGoodsReceiptLine(
                goodsReceipt.getId(), line.getId(), receipt.quantity());
            receiptLine.assignInstitutionId(institutionId);
            receiptLines.add(receiptLine);
            if (line.getInventoryItemId() != null) {
                ProcurementInventoryItem item = inventoryItems.findByIdAndInstitutionIdForUpdate(
                    line.getInventoryItemId(), institutionId)
                    .orElseThrow(() -> new IllegalArgumentException("Linked inventory item is unavailable"));
                item.adjustStock(receipt.quantity());
                ProcurementStockMovement movement = new ProcurementStockMovement(item.getId(),
                    ProcurementStockMovement.Type.RECEIPT, receipt.quantity(),
                    "Received against " + order.getOrderNumber(), null, null, order.getId(), actorId);
                movement.assignInstitutionId(institutionId);
                stockMovements.save(movement);
            }
            goodsReceiptLines.saveAll(receiptLines);
        }
        boolean anyReceived = lines.stream().anyMatch(line -> line.getReceivedQuantity().signum() > 0);
        boolean allReceived = !lines.isEmpty() && lines.stream()
            .allMatch(line -> line.getReceivedQuantity().compareTo(line.getQuantity()) == 0);
        order.updateReceiptStatus(anyReceived, allReceived);
        audit.record(actorId, "RECEIVE", "PROCUREMENT_PURCHASE_ORDER", orderId.toString(),
            "Purchase order receipt recorded");
        return purchaseOrderResponse(order, institutionId);
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.InventoryResponse> inventory() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return inventoryItems.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .map(this::inventoryResponse).toList();
    }

    @Transactional
    public ProcurementDtos.InventoryResponse createInventoryItem(ProcurementDtos.InventoryRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String itemCode = required(request.itemCode()).toUpperCase();
        if (inventoryItems.existsByInstitutionIdAndItemCodeIgnoreCase(institutionId, itemCode)) {
            throw new IllegalArgumentException("Inventory item code is already in use");
        }
        requireActiveCampus(request.campusId(), institutionId);
        ProcurementInventoryItem item = new ProcurementInventoryItem(itemCode, required(request.name()),
            required(request.category()), required(request.unitOfMeasure()), request.campusId(), BigDecimal.ZERO,
            request.reorderLevel());
        item.assignInstitutionId(institutionId);
        inventoryItems.save(item);
        audit.record(actorId(), "CREATE", "PROCUREMENT_INVENTORY_ITEM", item.getId().toString(),
            "Inventory item " + itemCode + " created");
        return inventoryResponse(item);
    }

    @Transactional
    public ProcurementDtos.InventoryResponse updateInventoryItem(
        UUID itemId, ProcurementDtos.InventoryRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementInventoryItem item = inventoryItems.findByIdAndInstitutionIdForUpdate(itemId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Inventory item not found"));
        if (!item.getItemCode().equalsIgnoreCase(required(request.itemCode()))) {
            throw new IllegalArgumentException("Inventory item codes cannot be changed");
        }
        requireActiveCampus(request.campusId(), institutionId);
        item.update(required(request.name()), required(request.category()), required(request.unitOfMeasure()),
            request.campusId(), request.reorderLevel(), request.active());
        audit.record(actorId(), "UPDATE", "PROCUREMENT_INVENTORY_ITEM", itemId.toString(),
            "Inventory item details updated");
        return inventoryResponse(item);
    }

    @Transactional
    public ProcurementDtos.StockMovementResponse createStockMovement(
        UUID itemId, ProcurementDtos.StockMovementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ProcurementInventoryItem item = inventoryItems.findByIdAndInstitutionIdForUpdate(itemId, institutionId)
            .filter(ProcurementInventoryItem::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active inventory item not found"));
        BigDecimal change;
        if (request.type() == ProcurementStockMovement.Type.ISSUE) {
            if (request.quantity().signum() <= 0) {
                throw new IllegalArgumentException("Issue quantity must be greater than zero");
            }
            if (request.departmentId() == null) {
                throw new IllegalArgumentException("A department is required for stock issues");
            }
            requireDepartment(request.departmentId(), institutionId);
            if (request.issuedTo() != null) requireActiveStaff(request.issuedTo(), institutionId);
            change = request.quantity().negate();
        } else if (request.type() == ProcurementStockMovement.Type.ADJUSTMENT) {
            if (request.quantity().signum() == 0) {
                throw new IllegalArgumentException("Adjustment quantity cannot be zero");
            }
            if (request.departmentId() != null || request.issuedTo() != null) {
                throw new IllegalArgumentException("Adjustments cannot be assigned to a department or staff member");
            }
            change = request.quantity();
        } else {
            throw new IllegalArgumentException("Receipts must be recorded against a purchase order");
        }
        item.adjustStock(change);
        ProcurementStockMovement movement = new ProcurementStockMovement(itemId, request.type(), change,
            required(request.reason()), request.departmentId(), request.issuedTo(), null, actorId);
        movement.assignInstitutionId(institutionId);
        stockMovements.save(movement);
        audit.record(actorId, request.type().name(), "PROCUREMENT_INVENTORY_ITEM", itemId.toString(),
            "Stock changed by " + change + " " + item.getUnitOfMeasure() + ": " + request.reason());
        return stockMovementResponse(movement);
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.StockMovementResponse> stockMovements(UUID itemId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireInventoryItem(itemId, institutionId);
        return stockMovements.findAllByInstitutionIdAndInventoryItemIdOrderByRecordedAtDesc(
            institutionId, itemId).stream().map(this::stockMovementResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.AssetResponse> assets() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return assets.findAllByInstitutionIdOrderByAssetTagAsc(institutionId).stream()
            .map(this::assetResponse).toList();
    }

    @Transactional
    public ProcurementDtos.AssetResponse createAsset(ProcurementDtos.AssetRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String assetTag = required(request.assetTag()).toUpperCase();
        if (assets.existsByInstitutionIdAndAssetTagIgnoreCase(institutionId, assetTag)) {
            throw new IllegalArgumentException("Asset tag is already in use");
        }
        validateAssetReferences(request, institutionId);
        ProcurementAsset asset = new ProcurementAsset(assetTag, required(request.name()), required(request.category()),
            clean(request.serialNumber()), request.campusId(), request.departmentId(), request.assignedTo(),
            request.inventoryItemId(), request.acquiredOn(), request.acquisitionCost(),
            validateCurrency(request.currency(), institutionId), cleanOrEmpty(request.notes()));
        asset.assignInstitutionId(institutionId);
        assets.save(asset);
        audit.record(actorId(), "CREATE", "PROCUREMENT_ASSET", asset.getId().toString(),
            "Asset " + assetTag + " added to the register");
        return assetResponse(asset);
    }

    @Transactional
    public ProcurementDtos.AssetResponse updateAsset(UUID assetId, ProcurementDtos.AssetRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = assets.findByIdAndInstitutionIdForUpdate(assetId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
        if (!asset.getAssetTag().equalsIgnoreCase(required(request.assetTag()))) {
            throw new IllegalArgumentException("Asset tags cannot be changed");
        }
        validateAssetReferences(request, institutionId);
        asset.update(required(request.name()), required(request.category()), clean(request.serialNumber()),
            request.campusId(), request.departmentId(), request.assignedTo(), request.acquiredOn(),
            request.inventoryItemId(), request.acquisitionCost(), validateCurrency(request.currency(), institutionId),
            cleanOrEmpty(request.notes()));
        audit.record(actorId(), "UPDATE", "PROCUREMENT_ASSET", assetId.toString(), "Asset details updated");
        return assetResponse(asset);
    }

    @Transactional
    public ProcurementDtos.AssetResponse changeAssetStatus(UUID assetId, ProcurementDtos.AssetStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.status() == ProcurementAsset.Status.DISPOSED) {
            throw new IllegalArgumentException("Asset disposal must be approved through the disposal workflow");
        }
        ProcurementAsset asset = assets.findByIdAndInstitutionIdForUpdate(assetId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
        ProcurementAsset.Status previous = asset.getStatus();
        asset.setStatus(request.status());
        audit.record(actorId(), "STATUS_CHANGE", "PROCUREMENT_ASSET", assetId.toString(),
            "Asset status changed from " + previous + " to " + request.status());
        return assetResponse(asset);
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.DepartmentOption> departmentOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return academicUnits.findAllByInstitutionIdAndTypeOrderByCodeAsc(institutionId, AcademicUnitType.DEPARTMENT)
            .stream().filter(AcademicUnit::isActive)
            .map(row -> new ProcurementDtos.DepartmentOption(row.getId(), row.getCode(), row.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.CampusOption> campusOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return campuses.findAllByInstitutionId(institutionId).stream().filter(Campus::isActive)
            .map(row -> new ProcurementDtos.CampusOption(row.getId(), row.getCode(), row.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcurementDtos.StaffOption> staffOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<StaffProfile> profiles = staffProfiles.findAllByInstitutionIdAndEmploymentStatusOrderByEmployeeNumberAsc(
            institutionId, StaffEmploymentStatus.ACTIVE);
        Map<UUID, UserAccount> usersById = accounts.findAllByInstitutionIdAndIdIn(institutionId,
            profiles.stream().map(StaffProfile::getAccountId).toList()).stream()
            .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        return profiles.stream().filter(profile -> usersById.containsKey(profile.getAccountId()))
            .map(profile -> {
                UserAccount account = usersById.get(profile.getAccountId());
                return new ProcurementDtos.StaffOption(account.getId(), profile.getEmployeeNumber(),
                    account.getFirstName() + " " + account.getLastName(), profile.getJobTitle());
            }).toList();
    }

    @Transactional(readOnly = true)
    public ProcurementDtos.CurrencyOption currencyOption() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return new ProcurementDtos.CurrencyOption(currentInstitution(institutionId).getCurrency());
    }

    private void saveRequisitionLines(ProcurementRequisition requisition,
                                     List<ProcurementDtos.RequisitionLineRequest> requests, UUID institutionId) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("A requisition must contain at least one line");
        }
        List<ProcurementRequisitionLine> rows = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            ProcurementDtos.RequisitionLineRequest request = requests.get(index);
            String description = required(request.itemDescription());
            String unit = required(request.unitOfMeasure());
            if (request.inventoryItemId() != null) {
                ProcurementInventoryItem item = requireInventoryItem(request.inventoryItemId(), institutionId);
                if (!item.isActive()) throw new IllegalArgumentException("An inactive inventory item cannot be requested");
                if (!item.getUnitOfMeasure().equalsIgnoreCase(unit)) {
                    throw new IllegalArgumentException("The selected inventory item's unit of measure does not match");
                }
                description = item.getName();
            }
            ProcurementRequisitionLine line = new ProcurementRequisitionLine(requisition.getId(), index + 1,
                request.inventoryItemId(), description, request.quantity(), unit, request.estimatedUnitCost());
            line.assignInstitutionId(institutionId);
            rows.add(line);
        }
        requisitionLines.saveAll(rows);
    }

    private void validateAssetReferences(ProcurementDtos.AssetRequest request, UUID institutionId) {
        requireActiveCampus(request.campusId(), institutionId);
        requireDepartment(request.departmentId(), institutionId);
        if (request.assignedTo() != null) requireActiveStaff(request.assignedTo(), institutionId);
        if (request.inventoryItemId() != null) requireInventoryItem(request.inventoryItemId(), institutionId);
        if (request.acquiredOn().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Asset acquisition date cannot be in the future");
        }
    }

    private void requireDepartment(UUID departmentId, UUID institutionId) {
        academicUnits.findByIdAndInstitutionId(departmentId, institutionId)
            .filter(unit -> unit.getType() == AcademicUnitType.DEPARTMENT && unit.isActive())
            .orElseThrow(() -> new IllegalArgumentException("Active department not found"));
    }

    private void requireActiveCampus(UUID campusId, UUID institutionId) {
        campuses.findByIdAndInstitutionId(campusId, institutionId)
            .filter(Campus::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active campus not found"));
    }

    private StaffProfile requireActiveStaff(UUID accountId, UUID institutionId) {
        return staffProfiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .filter(profile -> profile.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active staff member not found"));
    }

    private ProcurementInventoryItem requireInventoryItem(UUID itemId, UUID institutionId) {
        return inventoryItems.findByIdAndInstitutionId(itemId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Inventory item not found"));
    }

    private void validateNeededBy(LocalDate neededBy) {
        if (neededBy.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Required-by date cannot be in the past");
        }
    }

    private String validateCurrency(String currency, UUID institutionId) {
        String normalized = required(currency).toUpperCase();
        String institutionCurrency = currentInstitution(institutionId).getCurrency();
        if (!normalized.equals(institutionCurrency)) {
            throw new IllegalArgumentException("Asset currency must match the institution currency");
        }
        return normalized;
    }

    private Institution currentInstitution(UUID institutionId) {
        return institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Institution context is unavailable"));
    }

    private ProcurementDtos.SupplierResponse supplierResponse(ProcurementSupplier row) {
        return new ProcurementDtos.SupplierResponse(row.getId(), row.getName(), row.getRegistrationNumber(),
            row.getTaxNumber(), row.getContactName(), row.getEmail(), row.getPhone(), row.getAddress(),
            row.getComplianceExpiresOn(), row.getNotes(), row.getStatus());
    }

    private ProcurementDtos.RequisitionResponse requisitionResponse(ProcurementRequisition row, UUID institutionId) {
        List<ProcurementDtos.RequisitionLineResponse> lines =
            requisitionLines.findAllByInstitutionIdAndRequisitionIdOrderByLineNumberAsc(institutionId, row.getId())
                .stream().map(line -> new ProcurementDtos.RequisitionLineResponse(line.getId(), line.getLineNumber(),
                    line.getInventoryItemId(), line.getItemDescription(), line.getQuantity(),
                    line.getUnitOfMeasure(), line.getEstimatedUnitCost())).toList();
        return new ProcurementDtos.RequisitionResponse(row.getId(), row.getRequisitionNumber(),
            row.getDepartmentId(), row.getRequestedBy(), row.getPurpose(), row.getNeededBy(), row.getDecisionNote(),
            row.getDecidedBy(), row.getDecidedAt(), row.getStatus(), lines);
    }

    private ProcurementDtos.PurchaseOrderResponse purchaseOrderResponse(
        ProcurementPurchaseOrder row, UUID institutionId) {
        List<ProcurementDtos.PurchaseOrderLineResponse> lines =
            purchaseOrderLines.findAllByInstitutionIdAndPurchaseOrderIdOrderByLineNumberAsc(institutionId, row.getId())
                .stream().map(line -> new ProcurementDtos.PurchaseOrderLineResponse(line.getId(), line.getLineNumber(),
                    line.getInventoryItemId(), line.getItemDescription(), line.getQuantity(),
                    line.getReceivedQuantity(), line.getUnitOfMeasure(), line.getUnitCost())).toList();
        return new ProcurementDtos.PurchaseOrderResponse(row.getId(), row.getOrderNumber(), row.getRequisitionId(),
            row.getSupplierId(), row.getCurrency(), row.getExpectedOn(), row.getNotes(), row.getOrderedAt(),
            row.getStatus(), lines);
    }

    private ProcurementDtos.InventoryResponse inventoryResponse(ProcurementInventoryItem row) {
        return new ProcurementDtos.InventoryResponse(row.getId(), row.getItemCode(), row.getName(),
            row.getCategory(), row.getUnitOfMeasure(), row.getCampusId(), row.getQuantityOnHand(),
            row.getReorderLevel(), row.isActive() && row.getQuantityOnHand().compareTo(row.getReorderLevel()) <= 0,
            row.isActive());
    }

    private ProcurementDtos.StockMovementResponse stockMovementResponse(ProcurementStockMovement row) {
        return new ProcurementDtos.StockMovementResponse(row.getId(), row.getInventoryItemId(), row.getType(),
            row.getQuantityChange(), row.getReason(), row.getDepartmentId(), row.getIssuedTo(),
            row.getRelatedOrderId(), row.getRecordedBy(), row.getRecordedAt());
    }

    private ProcurementDtos.AssetResponse assetResponse(ProcurementAsset row) {
        return new ProcurementDtos.AssetResponse(row.getId(), row.getAssetTag(), row.getName(), row.getCategory(),
            row.getSerialNumber(), row.getCampusId(), row.getDepartmentId(), row.getAssignedTo(),
            row.getInventoryItemId(), row.getAcquiredOn(), row.getAcquisitionCost(), row.getCurrency(),
            row.getNotes(), row.getStatus());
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

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String cleanOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
