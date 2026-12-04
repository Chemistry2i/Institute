package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "governance_meetings")
public class GovernanceMeeting extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "scope_level", nullable = false, length = 20)
    private String scopeLevel = "DEPARTMENT";

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(length = 140)
    private String location;

    @Column(length = 2000)
    private String agenda;

    @Column(length = 4000)
    private String minutes;

    @Column(name = "attendance_summary", length = 1000)
    private String attendanceSummary;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected GovernanceMeeting() {}

    public GovernanceMeeting(UUID academicUnitId, String scopeLevel, String title, Instant scheduledAt,
                             String location, String agenda, UUID createdBy) {
        this.academicUnitId = academicUnitId;
        this.scopeLevel = scopeLevel;
        this.title = title;
        this.scheduledAt = scheduledAt;
        this.location = location;
        this.agenda = agenda;
        this.createdBy = createdBy;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getScopeLevel() { return scopeLevel; }
    public String getTitle() { return title; }
    public Instant getScheduledAt() { return scheduledAt; }
    public String getLocation() { return location; }
    public String getAgenda() { return agenda; }
    public String getMinutes() { return minutes; }
    public String getAttendanceSummary() { return attendanceSummary; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void recordMinutes(String minutes, String attendanceSummary, String status) {
        this.minutes = minutes;
        this.attendanceSummary = attendanceSummary;
        this.status = status;
    }
}
