package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_training_requests")
public class StaffTrainingRequest extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "training_title", nullable = false, length = 200)
    private String trainingTitle;

    @Column(name = "provider", length = 200)
    private String provider;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "cost", precision = 18, scale = 2)
    private BigDecimal cost;

    @Column(name = "currency", length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TrainingRequestStatus status = TrainingRequestStatus.PENDING;

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffTrainingRequest() {}

    public StaffTrainingRequest(UUID accountId, String trainingTitle, String provider,
                                LocalDate startDate, LocalDate endDate, BigDecimal cost,
                                String currency, UUID requestedBy) {
        this.accountId = accountId;
        this.trainingTitle = trainingTitle;
        this.provider = provider;
        this.startDate = startDate;
        this.endDate = endDate;
        this.cost = cost;
        this.currency = currency;
    }

    public UUID getAccountId() { return accountId; }
    public String getTrainingTitle() { return trainingTitle; }
    public String getProvider() { return provider; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getCost() { return cost; }
    public String getCurrency() { return currency; }
    public TrainingRequestStatus getStatus() { return status; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void decide(TrainingRequestStatus status, UUID actorId) {
        if (this.status != TrainingRequestStatus.PENDING) {
            throw new IllegalArgumentException("Only pending training requests can be decided");
        }
        if (status != TrainingRequestStatus.APPROVED && status != TrainingRequestStatus.REJECTED) {
            throw new IllegalArgumentException("Training request decision must be approved or rejected");
        }
        this.status = status;
        this.approvedBy = actorId;
    }
}
