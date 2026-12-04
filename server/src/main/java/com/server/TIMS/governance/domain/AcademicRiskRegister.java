package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_risk_registers")
public class AcademicRiskRegister extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false, length = 20)
    private String severity = "MEDIUM";

    @Column(name = "mitigation_plan", nullable = false, length = 1000)
    private String mitigationPlan;

    @Column(name = "owner_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID ownerAccountId;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "identified_on", nullable = false)
    private LocalDate identifiedOn;

    protected AcademicRiskRegister() {}

    public AcademicRiskRegister(UUID academicUnitId, String title, String category, String severity,
                                String mitigationPlan, UUID ownerAccountId, LocalDate identifiedOn) {
        this.academicUnitId = academicUnitId;
        this.title = title;
        this.category = category;
        this.severity = severity;
        this.mitigationPlan = mitigationPlan;
        this.ownerAccountId = ownerAccountId;
        this.identifiedOn = identifiedOn;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getSeverity() { return severity; }
    public String getMitigationPlan() { return mitigationPlan; }
    public UUID getOwnerAccountId() { return ownerAccountId; }
    public String getStatus() { return status; }
    public LocalDate getIdentifiedOn() { return identifiedOn; }

    public void updateStatus(String status, String mitigationPlan) {
        this.status = status;
        if (mitigationPlan != null && !mitigationPlan.isBlank()) this.mitigationPlan = mitigationPlan;
    }
}
