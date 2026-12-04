package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "unit_resource_requests")
public class UnitResourceRequest extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "request_type", nullable = false, length = 30)
    private String requestType;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 1000)
    private String justification;

    @Column(name = "estimated_amount", precision = 14, scale = 2)
    private BigDecimal estimatedAmount;

    @Column(length = 3)
    private String currency;

    @Column(nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected UnitResourceRequest() {}

    public UnitResourceRequest(UUID academicUnitId, String requestType, String title, String justification,
                               BigDecimal estimatedAmount, String currency, String priority, UUID requestedBy) {
        this.academicUnitId = academicUnitId;
        this.requestType = requestType;
        this.title = title;
        this.justification = justification;
        this.estimatedAmount = estimatedAmount;
        this.currency = currency;
        this.priority = priority;
        this.requestedBy = requestedBy;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getRequestType() { return requestType; }
    public String getTitle() { return title; }
    public String getJustification() { return justification; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public String getCurrency() { return currency; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void transitionTo(String status) { this.status = status; }
}
