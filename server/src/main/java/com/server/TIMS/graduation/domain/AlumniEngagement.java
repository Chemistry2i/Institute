package com.server.TIMS.graduation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "alumni_engagements")
public class AlumniEngagement extends InstitutionScopedEntity {
    @Column(name = "alumni_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID alumniId;

    @Enumerated(EnumType.STRING)
    @Column(name = "engagement_type", nullable = false, length = 20)
    private AlumniEngagementType engagementType;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AlumniEngagement() {}

    public AlumniEngagement(UUID alumniId, AlumniEngagementType engagementType, String title,
                            String description, LocalDate occurredOn, UUID createdBy) {
        this.alumniId = alumniId;
        this.engagementType = engagementType;
        this.title = title;
        this.description = description;
        this.occurredOn = occurredOn;
        this.createdBy = createdBy;
    }

    public UUID getAlumniId() { return alumniId; }
    public AlumniEngagementType getEngagementType() { return engagementType; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getOccurredOn() { return occurredOn; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
