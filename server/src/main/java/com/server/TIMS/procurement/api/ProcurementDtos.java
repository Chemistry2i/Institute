package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.domain.ProcurementAsset;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrder;
import com.server.TIMS.procurement.domain.ProcurementRequisition;
import com.server.TIMS.procurement.domain.ProcurementStockMovement;
import com.server.TIMS.procurement.domain.ProcurementSupplier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ProcurementDtos {
    private ProcurementDtos() { }

    public record OverviewResponse(long activeSuppliers, long pendingSuppliers, long openRequisitions,
                                   long approvedRequisitions, long openPurchaseOrders, long lowStockItems,
                                   long inventoryItems, long trackedAssets, long assetsUnderRepair) { }

    public record SupplierRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 80) String registrationNumber,
        @Size(max = 80) String taxNumber,
        @NotBlank @Size(max = 120) String contactName,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Size(max = 300) String address,
        LocalDate complianceExpiresOn,
        @Size(max = 1200) String notes) { }

    public record SupplierStatusRequest(@NotNull ProcurementSupplier.Status status) { }
    public record SupplierResponse(UUID id, String name, String registrationNumber, String taxNumber,
                                   String contactName, String email, String phone, String address,
                                   LocalDate complianceExpiresOn, String notes,
                                   ProcurementSupplier.Status status) { }

    public record RequisitionLineRequest(UUID inventoryItemId,
        @NotBlank @Size(max = 240) String itemDescription,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
        @NotBlank @Size(max = 32) String unitOfMeasure,
        @NotNull @DecimalMin(value = "0") BigDecimal estimatedUnitCost) { }

    public record RequisitionRequest(@NotNull UUID departmentId,
        @NotBlank @Size(max = 1000) String purpose,
        @NotNull LocalDate neededBy,
        @NotNull @Size(min = 1, max = 100) List<@Valid RequisitionLineRequest> lines) { }

    public record RequisitionDecisionRequest(@NotNull Boolean approved, @Size(max = 1200) String note,
                                             UUID budgetId) { }
    public record RequisitionLineResponse(UUID id, int lineNumber, UUID inventoryItemId,
        String itemDescription, BigDecimal quantity, String unitOfMeasure, BigDecimal estimatedUnitCost) { }
    public record RequisitionResponse(UUID id, String requisitionNumber, UUID departmentId, UUID requestedBy,
        String purpose, LocalDate neededBy, String decisionNote, UUID decidedBy, Instant decidedAt,
        ProcurementRequisition.Status status, List<RequisitionLineResponse> lines) { }

    public record PurchaseOrderLineRequest(@NotNull UUID requisitionLineId,
        @NotNull @DecimalMin(value = "0") BigDecimal unitCost) { }
    public record PurchaseOrderRequest(@NotNull UUID supplierId, LocalDate expectedOn,
        @Size(max = 1200) String notes,
        @NotNull @Size(min = 1, max = 100) List<@Valid PurchaseOrderLineRequest> lines) { }
    public record ReceiptLineRequest(@NotNull UUID orderLineId, @NotNull @Positive BigDecimal quantity) { }
    public record ReceiptRequest(@NotNull @Size(min = 1, max = 100) List<@Valid ReceiptLineRequest> lines) { }
    public record PurchaseOrderLineResponse(UUID id, int lineNumber, UUID inventoryItemId, String itemDescription,
        BigDecimal quantity, BigDecimal receivedQuantity, String unitOfMeasure, BigDecimal unitCost) { }
    public record PurchaseOrderResponse(UUID id, String orderNumber, UUID requisitionId, UUID supplierId,
        String currency, LocalDate expectedOn, String notes, Instant orderedAt, ProcurementPurchaseOrder.Status status,
        List<PurchaseOrderLineResponse> lines) { }

    public record InventoryRequest(@NotBlank @Size(max = 48) String itemCode,
        @NotBlank @Size(max = 180) String name, @NotBlank @Size(max = 80) String category,
        @NotBlank @Size(max = 32) String unitOfMeasure, @NotNull UUID campusId,
        @NotNull @DecimalMin(value = "0") BigDecimal reorderLevel, @NotNull Boolean active) { }
    public record InventoryResponse(UUID id, String itemCode, String name, String category, String unitOfMeasure,
        UUID campusId, BigDecimal quantityOnHand, BigDecimal reorderLevel, boolean lowStock, boolean active) { }
    public record StockMovementRequest(@NotNull ProcurementStockMovement.Type type, @NotNull BigDecimal quantity,
        UUID departmentId, UUID issuedTo, @NotBlank @Size(max = 500) String reason) { }
    public record StockMovementResponse(UUID id, UUID inventoryItemId, ProcurementStockMovement.Type type,
        BigDecimal quantityChange, String reason, UUID departmentId, UUID issuedTo, UUID relatedOrderId,
        UUID recordedBy, Instant recordedAt) { }

    public record AssetRequest(@NotBlank @Size(max = 48) String assetTag, @NotBlank @Size(max = 180) String name,
        @NotBlank @Size(max = 80) String category, @Size(max = 100) String serialNumber,
        @NotNull UUID campusId, @NotNull UUID departmentId, UUID assignedTo, UUID inventoryItemId,
        @NotNull LocalDate acquiredOn, @NotNull @DecimalMin(value = "0") BigDecimal acquisitionCost,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency, @Size(max = 1000) String notes) { }
    public record AssetStatusRequest(@NotNull ProcurementAsset.Status status) { }
    public record AssetResponse(UUID id, String assetTag, String name, String category, String serialNumber,
        UUID campusId, UUID departmentId, UUID assignedTo, UUID inventoryItemId, LocalDate acquiredOn,
        BigDecimal acquisitionCost, String currency, String notes, ProcurementAsset.Status status) { }

    public record DepartmentOption(UUID id, String code, String name) { }
    public record CampusOption(UUID id, String code, String name) { }
    public record StaffOption(UUID accountId, String employeeNumber, String name, String jobTitle) { }
    public record CurrencyOption(String code) { }
}
