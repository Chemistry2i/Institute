package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "staff_training_records")
public class StaffTrainingRecord extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "training_request_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID trainingRequestId;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "outcome", length = 2000)
    private String outcome;

    @Column(name = "certificate_reference", length = 100)
    private String certificateReference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffTrainingRecord() {}

    public StaffTrainingRecord(UUID accountId, UUID trainingRequestId,
                               LocalDateTime completedAt, String outcome,
                               String certificateReference) {
        this.accountId = accountId;
        this.trainingRequestId = trainingRequestId;
        this.completedAt = completedAt;
        this.outcome = outcome;
        this.certificateReference = certificateReference;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getTrainingRequestId() { return trainingRequestId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getOutcome() { return outcome; }
    public String getCertificateReference() { return certificateReference; }
    public Instant getCreatedAt() { return createdAt; }
}
