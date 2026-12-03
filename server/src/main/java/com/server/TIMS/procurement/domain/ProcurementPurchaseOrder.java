package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "procurement_purchase_orders")
public class ProcurementPurchaseOrder extends InstitutionScopedEntity {
    public enum Status { ORDERED, PARTIALLY_RECEIVED, RECEIVED, CANCELLED }

    @Column(name = "order_number", nullable = false, length = 32)
    private String orderNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requisition_id", nullable = false, length = 36)
    private UUID requisitionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "supplier_id", nullable = false, length = 36)
    private UUID supplierId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", nullable = false, length = 36)
    private UUID createdBy;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "expected_on")
    private LocalDate expectedOn;

    @Column(nullable = false, length = 1200)
    private String notes;

    @Column(name = "ordered_at", nullable = false)
    private Instant orderedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ORDERED;

    protected ProcurementPurchaseOrder() { }

    public ProcurementPurchaseOrder(String orderNumber, UUID requisitionId, UUID supplierId, UUID createdBy,
                                    String currency, LocalDate expectedOn, String notes) {
        this.orderNumber = orderNumber;
        this.requisitionId = requisitionId;
        this.supplierId = supplierId;
        this.createdBy = createdBy;
        this.currency = currency;
        this.expectedOn = expectedOn;
        this.notes = notes;
    }

    public void updateReceiptStatus(boolean anyReceived, boolean allReceived) {
        if (allReceived) status = Status.RECEIVED;
        else if (anyReceived) status = Status.PARTIALLY_RECEIVED;
    }

    public String getOrderNumber() { return orderNumber; }
    public UUID getRequisitionId() { return requisitionId; }
    public UUID getSupplierId() { return supplierId; }
    public UUID getCreatedBy() { return createdBy; }
    public String getCurrency() { return currency; }
    public LocalDate getExpectedOn() { return expectedOn; }
    public String getNotes() { return notes; }
    public Instant getOrderedAt() { return orderedAt; }
    public Status getStatus() { return status; }
}
