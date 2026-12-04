package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bursaries", uniqueConstraints = @UniqueConstraint(
    name = "uq_bursaries_code", columnNames = {"institution_id", "code"}))
public class Bursary extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40) private String code;
    @Column(nullable = false, length = 180) private String name;
    @Column(name = "description", length = 1000) private String description;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "award_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal awardAmount;
    @Column(name = "eligibility_criteria", length = 2000) private String eligibilityCriteria;
    @Column(name = "opens_on", nullable = false) private LocalDate opensOn;
    @Column(name = "closes_on", nullable = false) private LocalDate closesOn;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    protected Bursary() {}

    public Bursary(String code, String name, String description, String currency,
                   BigDecimal awardAmount, String eligibilityCriteria,
                   LocalDate opensOn, LocalDate closesOn, UUID createdBy) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.currency = currency;
        this.awardAmount = awardAmount;
        this.eligibilityCriteria = eligibilityCriteria;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.createdBy = createdBy;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCurrency() { return currency; }
    public BigDecimal getAwardAmount() { return awardAmount; }
    public String getEligibilityCriteria() { return eligibilityCriteria; }
    public LocalDate getOpensOn() { return opensOn; }
    public LocalDate getClosesOn() { return closesOn; }
    public boolean isActive() { return active; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String name, String description, String currency,
                       BigDecimal awardAmount, String eligibilityCriteria,
                       LocalDate opensOn, LocalDate closesOn) {
        this.name = name;
        this.description = description;
        this.currency = currency;
        this.awardAmount = awardAmount;
        this.eligibilityCriteria = eligibilityCriteria;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
    }

    public void changeActive(boolean active) { this.active = active; }
}