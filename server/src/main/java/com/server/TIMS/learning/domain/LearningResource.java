package com.server.TIMS.learning.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "learning_resources")
public class LearningResource extends InstitutionScopedEntity {
    @Column(name = "offering_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID offeringId;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(nullable = false, length = 1000)
    private String url;
    @Column(nullable = false)
    private boolean published;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LearningResource() {}

    public LearningResource(UUID offeringId, String title, String description, String url,
                            boolean published, UUID createdBy) {
        this.offeringId = offeringId;
        this.title = title;
        this.description = description;
        this.url = url;
        this.published = published;
        this.createdBy = createdBy;
    }

    public UUID getOfferingId() { return offeringId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getUrl() { return url; }
    public boolean isPublished() { return published; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String title, String description, String url, boolean published) {
        this.title = title;
        this.description = description;
        this.url = url;
        this.published = published;
    }
}
