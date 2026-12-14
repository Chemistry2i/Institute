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
@Table(name = "meeting_attendees")
public class MeetingAttendee extends InstitutionScopedEntity {
    @Column(name = "meeting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID meetingId;
    @Column(name = "user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID userId;
    @Column(name = "attended", nullable = false)
    private boolean attended;
    @Column(name = "apologies", length = 500)
    private String apologies;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected MeetingAttendee() {}

    public MeetingAttendee(UUID meetingId, UUID userId, boolean attended, String apologies) {
        this.meetingId = meetingId;
        this.userId = userId;
        this.attended = attended;
        this.apologies = apologies;
    }

    public UUID getMeetingId() { return meetingId; }
    public UUID getUserId() { return userId; }
    public boolean getAttended() { return attended; }
    public String getApologies() { return apologies; }
    public Instant getCreatedAt() { return createdAt; }
}
