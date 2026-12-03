package com.server.TIMS.accommodation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accommodation_maintenance")
public class MaintenanceRequest extends InstitutionScopedEntity {
    @Column(name = "room_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID roomId;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenancePriority priority;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenanceStatus status = MaintenanceStatus.OPEN;
    @Column(name = "reported_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reportedBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected MaintenanceRequest() {}

    public MaintenanceRequest(UUID roomId, String title, String description,
                              MaintenancePriority priority, UUID reportedBy) {
        this.roomId = roomId;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.reportedBy = reportedBy;
    }

    public UUID getRoomId() { return roomId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public MaintenancePriority getPriority() { return priority; }
    public MaintenanceStatus getStatus() { return status; }
    public UUID getReportedBy() { return reportedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public String getResolutionNote() { return resolutionNote; }
    public Instant getResolvedAt() { return resolvedAt; }

    public void updateStatus(MaintenanceStatus status, String resolutionNote) {
        if (this.status == MaintenanceStatus.RESOLVED || this.status == MaintenanceStatus.CANCELLED) {
            throw new IllegalArgumentException("Closed maintenance requests cannot be changed");
        }
        if (status == MaintenanceStatus.OPEN) {
            throw new IllegalArgumentException("Maintenance requests cannot be reopened");
        }
        if (status == MaintenanceStatus.CANCELLED) {
            this.status = status;
            this.resolutionNote = resolutionNote;
            this.resolvedAt = null;
            return;
        }
        if (status == MaintenanceStatus.RESOLVED && (resolutionNote == null || resolutionNote.isBlank())) {
            throw new IllegalArgumentException("A resolution note is required");
        }
        this.status = status;
        this.resolutionNote = resolutionNote;
        this.resolvedAt = status == MaintenanceStatus.RESOLVED ? Instant.now() : null;
    }
}
