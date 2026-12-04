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
@Table(name = "project_defence_schedules")
public class ProjectDefenceSchedule extends InstitutionScopedEntity {
    @Column(name = "research_project_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID researchProjectId;

    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(nullable = false, length = 140)
    private String venue;

    @Column(name = "panel_chair", length = 140)
    private String panelChair;

    @Column(length = 500)
    private String outcome;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    protected ProjectDefenceSchedule() {}

    public ProjectDefenceSchedule(UUID researchProjectId, UUID academicUnitId, Instant scheduledAt,
                                  String venue, String panelChair) {
        this.researchProjectId = researchProjectId;
        this.academicUnitId = academicUnitId;
        this.scheduledAt = scheduledAt;
        this.venue = venue;
        this.panelChair = panelChair;
    }

    public UUID getResearchProjectId() { return researchProjectId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public Instant getScheduledAt() { return scheduledAt; }
    public String getVenue() { return venue; }
    public String getPanelChair() { return panelChair; }
    public String getOutcome() { return outcome; }
    public String getStatus() { return status; }

    public void complete(String status, String outcome) {
        this.status = status;
        this.outcome = outcome;
    }
}
