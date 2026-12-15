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
 * An alumni chapter/association (e.g. regional or faculty-based chapter)
 * managed by alumni relations staff.
 */
@Entity
@Table(name = "alumni_chapters")
public class AlumniChapter extends InstitutionScopedEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 120)
    private String region;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AlumniChapter() {}

    public AlumniChapter(String name, String region, String description, UUID createdBy) {
        this.name = name;
        this.region = region;
        this.description = description;
        this.createdBy = createdBy;
    }

    public String getName() { return name; }
    public String getRegion() { return region; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void setActive(boolean active) { this.active = active; }
}
