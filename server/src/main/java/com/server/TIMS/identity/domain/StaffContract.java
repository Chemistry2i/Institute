package com.server.TIMS.identity.domain;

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
@Table(name = "staff_contracts")
public class StaffContract extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(name = "contract_type", nullable = false, length = 30)
    private String contractType;
    @Column(nullable = false, length = 80)
    private String reference;
    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;
    @Column(name = "ends_on")
    private LocalDate endsOn;
    @Column(name = "probation_ends_on")
    private LocalDate probationEndsOn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContractStatus status = ContractStatus.ACTIVE;
    @Column(length = 1000)
    private String notes;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffContract() {}

    public StaffContract(UUID accountId, String contractType, String reference, LocalDate startsOn,
                         LocalDate endsOn, String notes, UUID createdBy) {
        this.accountId = accountId;
        this.contractType = contractType;
        this.reference = reference;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.notes = notes;
        this.createdBy = createdBy;
    }

    public UUID getAccountId() { return accountId; }
    public String getContractType() { return contractType; }
    public String getReference() { return reference; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public LocalDate getProbationEndsOn() { return probationEndsOn; }
    public ContractStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void close() { status = ContractStatus.CLOSED; }
    public void setProbationEndsOn(LocalDate date) {
        if (date != null && date.isBefore(startsOn)) {
            throw new IllegalArgumentException("Probation cannot end before the contract starts");
        }
        if (date != null && endsOn != null && date.isAfter(endsOn)) {
            throw new IllegalArgumentException("Probation cannot end after the contract expires");
        }
        probationEndsOn = date;
    }
}
