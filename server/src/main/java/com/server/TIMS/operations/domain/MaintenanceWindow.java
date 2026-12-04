package com.server.TIMS.operations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "maintenance_windows")
public class MaintenanceWindow extends InstitutionScopedEntity {
    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(nullable = false)
    private boolean published = true;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancelled_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID cancelledBy;

    protected MaintenanceWindow() { }

    public MaintenanceWindow(String title, String message, Instant startsAt, Instant endsAt,
                             boolean published, UUID createdBy) {
        this.title = title;
        this.message = message;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.published = published;
        this.createdBy = createdBy;
    }

    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public boolean isPublished() { return published; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public UUID getCancelledBy() { return cancelledBy; }

    public void cancel(UUID actorId) {
        if (cancelledAt != null) throw new IllegalArgumentException("Maintenance window is already cancelled");
        cancelledAt = Instant.now();
        cancelledBy = actorId;
    }
}
