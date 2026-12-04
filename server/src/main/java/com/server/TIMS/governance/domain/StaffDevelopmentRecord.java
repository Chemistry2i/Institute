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
@Table(name = "staff_development_records")
public class StaffDevelopmentRecord extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "record_type", nullable = false, length = 30)
    private String recordType;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "provider_or_institution", length = 160)
    private String providerOrInstitution;

    @Column(nullable = false, length = 30)
    private String status = "PLANNED";

    @Column(name = "starts_on")
    private LocalDate startsOn;

    @Column(name = "completed_on")
    private LocalDate completedOn;

    @Column(length = 1000)
    private String notes;

    protected StaffDevelopmentRecord() {}

    public StaffDevelopmentRecord(UUID accountId, UUID academicUnitId, String recordType,
                                  String title, String providerOrInstitution, String status,
                                  LocalDate startsOn, LocalDate completedOn, String notes) {
        this.accountId = accountId;
        this.academicUnitId = academicUnitId;
        this.recordType = recordType;
        this.title = title;
        this.providerOrInstitution = providerOrInstitution;
        this.status = status;
        this.startsOn = startsOn;
        this.completedOn = completedOn;
        this.notes = notes;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getRecordType() { return recordType; }
    public String getTitle() { return title; }
    public String getProviderOrInstitution() { return providerOrInstitution; }
    public String getStatus() { return status; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getCompletedOn() { return completedOn; }
    public String getNotes() { return notes; }

    public void updateStatus(String status, LocalDate completedOn, String notes) {
        this.status = status;
        this.completedOn = completedOn;
        this.notes = notes;
    }
}
