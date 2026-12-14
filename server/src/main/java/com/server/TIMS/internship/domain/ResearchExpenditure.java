package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "research_expenditures")
public class ResearchExpenditure extends InstitutionScopedEntity {
    @Column(name = "funding_request_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID fundingRequestId;
    @Column(name = "project_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID projectId;
    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;
    @Column(name = "currency", length = 3)
    private String currency;
    @Column(name = "description", length = 1000)
    private String description;
    @Column(name = "spent_on")
    private LocalDate spentOn;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchExpenditure() {}

    public ResearchExpenditure(UUID fundingRequestId, UUID projectId, BigDecimal amount, String currency, String description, LocalDate spentOn, String status) {
        this.fundingRequestId = fundingRequestId;
        this.projectId = projectId;
        this.amount = amount;
        this.currency = currency;
        this.description = description;
        this.spentOn = spentOn;
        this.status = status;
    }

    public UUID getFundingRequestId() { return fundingRequestId; }
    public UUID getProjectId() { return projectId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getDescription() { return description; }
    public LocalDate getSpentOn() { return spentOn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
