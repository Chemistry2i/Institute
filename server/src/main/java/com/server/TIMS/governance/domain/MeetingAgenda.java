package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "meeting_agendas")
public class MeetingAgenda extends InstitutionScopedEntity {
    @Column(name = "meeting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID meetingId;
    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "description", length = 2000)
    private String description;
    @Column(name = "presenter_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID presenterId;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected MeetingAgenda() {}

    public MeetingAgenda(UUID meetingId, String title, String description, UUID presenterId, int sortOrder) {
        this.meetingId = meetingId;
        this.title = title;
        this.description = description;
        this.presenterId = presenterId;
        this.sortOrder = sortOrder;
    }

    public UUID getMeetingId() { return meetingId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public UUID getPresenterId() { return presenterId; }
    public int getSortOrder() { return sortOrder; }
    public Instant getCreatedAt() { return createdAt; }
}
