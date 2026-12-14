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
@Table(name = "meeting_minutes")
public class MeetingMinute extends InstitutionScopedEntity {
    @Column(name = "meeting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID meetingId;
    @Column(name = "minute_text", nullable = false, length = 4000)
    private String minuteText;
    @Column(name = "recorded_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recordedBy;
    @Column(name = "approved", nullable = false)
    private boolean approved;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected MeetingMinute() {}

    public MeetingMinute(UUID meetingId, String minuteText, UUID recordedBy, boolean approved) {
        this.meetingId = meetingId;
        this.minuteText = minuteText;
        this.recordedBy = recordedBy;
        this.approved = approved;
    }

    public UUID getMeetingId() { return meetingId; }
    public String getMinuteText() { return minuteText; }
    public UUID getRecordedBy() { return recordedBy; }
    public boolean getApproved() { return approved; }
    public Instant getCreatedAt() { return createdAt; }
}
