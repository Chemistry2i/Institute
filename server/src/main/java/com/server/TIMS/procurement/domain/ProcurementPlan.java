package com.server.TIMS.procurement.domain;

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
@Table(name = "procurement_plans")
public class ProcurementPlan extends InstitutionScopedEntity {
    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "academic_year", nullable = false, length = 30)
    private String academicYear;

    @Column(nullable = false, length = 160)
    private String department;

    @Column(name = "estimated_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedValue;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "prepared_by", nullable = false, length = 36)
    private UUID preparedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ProcurementPlan() {}

    public ProcurementPlan(String code, String title, String academicYear, String department,
                           BigDecimal estimatedValue, String currency, UUID preparedBy) {
        this.code = code;
        this.title = title;
        this.academicYear = academicYear;
        this.department = department;
        this.estimatedValue = estimatedValue;
        this.currency = currency;
        this.preparedBy = preparedBy;
    }

    public void approve() {
        if (!"DRAFT".equals(status)) {
            throw new IllegalArgumentException("Only draft procurement plans can be approved");
        }
        this.status = "APPROVED";
    }

    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getAcademicYear() { return academicYear; }
    public String getDepartment() { return department; }
    public BigDecimal getEstimatedValue() { return estimatedValue; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public UUID getPreparedBy() { return preparedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
