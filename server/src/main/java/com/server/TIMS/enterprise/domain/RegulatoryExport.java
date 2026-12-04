package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "regulatory_exports")
public class RegulatoryExport extends InstitutionScopedEntity {
    @Column(name = "export_type", nullable = false, length = 40)
    private String exportType;
    @Column(name = "academic_year", nullable = false, length = 30)
    private String academicYear;
    @Column(name = "record_count", nullable = false)
    private int recordCount;
    @Column(nullable = false, length = 600)
    private String summary;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RegulatoryExport() {}

    public RegulatoryExport(String exportType, String academicYear, int recordCount, String summary) {
        this.exportType = exportType;
        this.academicYear = academicYear;
        this.recordCount = recordCount;
        this.summary = summary;
    }

    public String getExportType() { return exportType; }
    public String getAcademicYear() { return academicYear; }
    public int getRecordCount() { return recordCount; }
    public String getSummary() { return summary; }
    public Instant getCreatedAt() { return createdAt; }
}
