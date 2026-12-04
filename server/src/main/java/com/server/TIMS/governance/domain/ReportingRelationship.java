package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "reporting_relationships")
public class ReportingRelationship extends InstitutionScopedEntity {
    @Column(name = "subordinate_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID subordinateAccountId;

    @Column(name = "supervisor_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID supervisorAccountId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "relationship_type", nullable = false, length = 40)
    private String relationshipType = "ACADEMIC_LINE";

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ReportingRelationship() {}

    public ReportingRelationship(UUID subordinateAccountId, UUID supervisorAccountId, UUID academicUnitId,
                                 String relationshipType, LocalDate startsOn, LocalDate endsOn, String notes) {
        this.subordinateAccountId = subordinateAccountId;
        this.supervisorAccountId = supervisorAccountId;
        this.academicUnitId = academicUnitId;
        this.relationshipType = relationshipType;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.notes = notes;
    }

    public UUID getSubordinateAccountId() { return subordinateAccountId; }
    public UUID getSupervisorAccountId() { return supervisorAccountId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getRelationshipType() { return relationshipType; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public boolean isActive() { return active; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }

    public void end(LocalDate endsOn) {
        this.active = false;
        this.endsOn = endsOn;
    }
}
