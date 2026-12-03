package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "research_milestones", uniqueConstraints = @UniqueConstraint(
    name = "uq_research_milestones_tenant_id", columnNames = {"institution_id", "id"}))
public class ResearchMilestone extends InstitutionScopedEntity {
    @Column(name = "project_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID projectId;
    @Column(nullable = false, length = 160)
    private String title;
    @Column(length = 1000)
    private String description;
    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResearchMilestoneStatus status = ResearchMilestoneStatus.PLANNED;
    @Column(name = "completed_at")
    private Instant completedAt;

    protected ResearchMilestone() {}

    public ResearchMilestone(UUID projectId, String title, String description, LocalDate dueOn) {
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.dueOn = dueOn;
    }

    public UUID getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getDueOn() { return dueOn; }
    public ResearchMilestoneStatus getStatus() { return status; }
    public Instant getCompletedAt() { return completedAt; }

    public void update(String title, String description, LocalDate dueOn, ResearchMilestoneStatus status) {
        this.title = title;
        this.description = description;
        this.dueOn = dueOn;
        this.status = status;
        this.completedAt = status == ResearchMilestoneStatus.COMPLETED ? Instant.now() : null;
    }
}
