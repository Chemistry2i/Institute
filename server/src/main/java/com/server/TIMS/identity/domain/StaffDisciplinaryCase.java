package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "staff_disciplinary_cases")
public class StaffDisciplinaryCase extends InstitutionScopedEntity {
    @Column(name = "case_reference", nullable = false, length = 60)
    private String caseReference;

    @Column(name = "staff_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    @Column(name = "staff_number", length = 60)
    private String staffNumber;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 2000)
    private String allegation;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "reported_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reportedBy;

    @Column(name = "reported_at")
    private Instant reportedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected StaffDisciplinaryCase() {}

    public StaffDisciplinaryCase(String caseReference, UUID staffAccountId, String staffNumber, String category,
                                 String allegation, UUID reportedBy) {
        this.caseReference = caseReference;
        this.staffAccountId = staffAccountId;
        this.staffNumber = staffNumber;
        this.category = category;
        this.allegation = allegation;
        this.reportedBy = reportedBy;
        this.reportedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getCaseReference() { return caseReference; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public String getStaffNumber() { return staffNumber; }
    public String getCategory() { return category; }
    public String getAllegation() { return allegation; }
    public String getStatus() { return status; }
    public UUID getReportedBy() { return reportedBy; }
    public Instant getReportedAt() { return reportedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void changeStatus(String newStatus) {
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }
}
