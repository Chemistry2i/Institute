package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * A saved, named configuration for a regulatory export pack
 * (pack type + default academic year + JSON filters), reusable from the
 * Enterprise Operations exports panel.
 */
@Entity
@Table(name = "regulatory_export_templates")
public class RegulatoryExportTemplate extends InstitutionScopedEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "pack_type", nullable = false, length = 60)
    private String packType;

    @Column(name = "academic_year", length = 30)
    private String academicYear;

    @Column(name = "filters_json", columnDefinition = "TEXT")
    private String filtersJson;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected RegulatoryExportTemplate() {}

    public RegulatoryExportTemplate(String name, String packType, String academicYear, String filtersJson, UUID createdBy) {
        this.name = name;
        this.packType = packType;
        this.academicYear = academicYear;
        this.filtersJson = filtersJson;
        this.createdBy = createdBy;
    }

    public String getName() { return name; }
    public String getPackType() { return packType; }
    public String getAcademicYear() { return academicYear; }
    public String getFiltersJson() { return filtersJson; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
