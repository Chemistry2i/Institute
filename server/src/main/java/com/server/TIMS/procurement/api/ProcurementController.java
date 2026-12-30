package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.application.ProcurementService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/procurement")
public class ProcurementController {
    private final ProcurementService service;

    public ProcurementController(ProcurementService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('procurement:read')")
    public ProcurementDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/suppliers")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.SupplierResponse> suppliers() {
        return service.suppliers();
    }

    @PostMapping("/suppliers")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.SupplierResponse createSupplier(@Valid @RequestBody ProcurementDtos.SupplierRequest request) {
        return service.createSupplier(request);
    }

    @PutMapping("/suppliers/{supplierId}")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.SupplierResponse updateSupplier(@PathVariable UUID supplierId,
        @Valid @RequestBody ProcurementDtos.SupplierRequest request) {
        return service.updateSupplier(supplierId, request);
    }

    @PatchMapping("/suppliers/{supplierId}/status")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.SupplierResponse changeSupplierStatus(@PathVariable UUID supplierId,
        @Valid @RequestBody ProcurementDtos.SupplierStatusRequest request) {
        return service.changeSupplierStatus(supplierId, request);
    }

    @GetMapping("/requisitions")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.RequisitionResponse> requisitions() {
        return service.requisitions();
    }

    @PostMapping("/requisitions")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.RequisitionResponse createRequisition(
        @Valid @RequestBody ProcurementDtos.RequisitionRequest request) {
        return service.createRequisition(request);
    }

    @PutMapping("/requisitions/{requisitionId}")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.RequisitionResponse updateRequisition(@PathVariable UUID requisitionId,
        @Valid @RequestBody ProcurementDtos.RequisitionRequest request) {
        return service.updateRequisition(requisitionId, request);
    }

    @PostMapping("/requisitions/{requisitionId}/submit")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.RequisitionResponse submitRequisition(@PathVariable UUID requisitionId) {
        return service.submitRequisition(requisitionId);
    }

    @PostMapping("/requisitions/{requisitionId}/decision")
    @PreAuthorize("hasAnyAuthority('procurement:approve', 'approval:act')")
    public ProcurementDtos.RequisitionResponse decideRequisition(@PathVariable UUID requisitionId,
        @Valid @RequestBody ProcurementDtos.RequisitionDecisionRequest request) {
        return service.decideRequisition(requisitionId, request);
    }

    @PostMapping("/requisitions/{requisitionId}/purchase-order")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.PurchaseOrderResponse createPurchaseOrder(@PathVariable UUID requisitionId,
        @Valid @RequestBody ProcurementDtos.PurchaseOrderRequest request) {
        return service.createPurchaseOrder(requisitionId, request);
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.PurchaseOrderResponse> purchaseOrders() {
        return service.purchaseOrders();
    }

    @PostMapping("/purchase-orders/{orderId}/receipts")
    @PreAuthorize("hasAuthority('procurement:receive')")
    public ProcurementDtos.PurchaseOrderResponse receivePurchaseOrder(@PathVariable UUID orderId,
        @Valid @RequestBody ProcurementDtos.ReceiptRequest request) {
        return service.receivePurchaseOrder(orderId, request);
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.InventoryResponse> inventory() {
        return service.inventory();
    }

    @PostMapping("/inventory")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.InventoryResponse createInventoryItem(
        @Valid @RequestBody ProcurementDtos.InventoryRequest request) {
        return service.createInventoryItem(request);
    }

    @PutMapping("/inventory/{itemId}")
    @PreAuthorize("hasAuthority('procurement:manage')")
    public ProcurementDtos.InventoryResponse updateInventoryItem(@PathVariable UUID itemId,
        @Valid @RequestBody ProcurementDtos.InventoryRequest request) {
        return service.updateInventoryItem(itemId, request);
    }

    @GetMapping("/inventory/{itemId}/movements")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.StockMovementResponse> stockMovements(@PathVariable UUID itemId) {
        return service.stockMovements(itemId);
    }

    @PostMapping("/inventory/{itemId}/movements")
    @PreAuthorize("hasAuthority('procurement:stock')")
    public ProcurementDtos.StockMovementResponse createStockMovement(@PathVariable UUID itemId,
        @Valid @RequestBody ProcurementDtos.StockMovementRequest request) {
        return service.createStockMovement(itemId, request);
    }

    @GetMapping("/assets")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.AssetResponse> assets() {
        return service.assets();
    }

    @PostMapping("/assets")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public ProcurementDtos.AssetResponse createAsset(@Valid @RequestBody ProcurementDtos.AssetRequest request) {
        return service.createAsset(request);
    }

    @PutMapping("/assets/{assetId}")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public ProcurementDtos.AssetResponse updateAsset(@PathVariable UUID assetId,
        @Valid @RequestBody ProcurementDtos.AssetRequest request) {
        return service.updateAsset(assetId, request);
    }

    @PatchMapping("/assets/{assetId}/status")
    @PreAuthorize("hasAuthority('procurement:assets')")
    public ProcurementDtos.AssetResponse changeAssetStatus(@PathVariable UUID assetId,
        @Valid @RequestBody ProcurementDtos.AssetStatusRequest request) {
        return service.changeAssetStatus(assetId, request);
    }

    @GetMapping("/options/departments")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.DepartmentOption> departments() {
        return service.departmentOptions();
    }

    @GetMapping("/options/campuses")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.CampusOption> campuses() {
        return service.campusOptions();
    }

    @GetMapping("/options/staff")
    @PreAuthorize("hasAuthority('procurement:read')")
    public List<ProcurementDtos.StaffOption> staff() {
        return service.staffOptions();
    }

    @GetMapping("/options/currency")
    @PreAuthorize("hasAuthority('procurement:read')")
    public ProcurementDtos.CurrencyOption currency() {
        return service.currencyOption();
    }
}
