package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "institutional_policies")
public class InstitutionalPolicy extends InstitutionScopedEntity {
    @Column(name = "policy_code", nullable = false, length = 60)
    private String policyCode;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    @Column(nullable = false, length = 1200)
    private String summary;

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InstitutionalPolicy() {}

    public InstitutionalPolicy(String policyCode, String title, String category, int versionNumber,
                               LocalDate effectiveDate, String summary) {
        this.policyCode = policyCode;
        this.title = title;
        this.category = category;
        this.versionNumber = versionNumber;
        this.effectiveDate = effectiveDate;
        this.summary = summary;
    }

    public void setStatus(String status) { this.status = status; }

    public String getPolicyCode() { return policyCode; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public int getVersionNumber() { return versionNumber; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public String getSummary() { return summary; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
