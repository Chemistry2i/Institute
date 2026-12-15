package com.server.TIMS.learning.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity(name = "LearningVideoConferenceSession")
@Table(name = "video_conference_sessions")
public class VideoConferenceSession extends InstitutionScopedEntity {
    @Column(name = "offering_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID offeringId;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "meeting_id", nullable = false, length = 120)
    private String meetingId;

    @Column(name = "host_url", length = 1000)
    private String hostUrl;

    @Column(name = "join_url", nullable = false, length = 1000)
    private String joinUrl;

    @Column(length = 80)
    private String passcode;

    @Column(name = "scheduled_start", nullable = false)
    private LocalDateTime scheduledStart;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes = 60;

    @Column(name = "recording_url", length = 1000)
    private String recordingUrl;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected VideoConferenceSession() {}

    public VideoConferenceSession(UUID offeringId, String provider, String title, String meetingId,
                                  String hostUrl, String joinUrl, String passcode,
                                  LocalDateTime scheduledStart, int durationMinutes, UUID createdBy) {
        this.offeringId = offeringId;
        this.provider = provider;
        this.title = title;
        this.meetingId = meetingId;
        this.hostUrl = hostUrl;
        this.joinUrl = joinUrl;
        this.passcode = passcode;
        this.scheduledStart = scheduledStart;
        this.durationMinutes = durationMinutes;
        this.createdBy = createdBy;
    }

    public void cancel() {
        if (!"COMPLETED".equals(status)) this.status = "CANCELLED";
    }

    public void attachRecording(String url) {
        this.recordingUrl = url;
        if ("SCHEDULED".equals(status)) this.status = "COMPLETED";
    }

    public UUID getOfferingId() { return offeringId; }
    public String getProvider() { return provider; }
    public String getTitle() { return title; }
    public String getMeetingId() { return meetingId; }
    public String getHostUrl() { return hostUrl; }
    public String getJoinUrl() { return joinUrl; }
    public String getPasscode() { return passcode; }
    public LocalDateTime getScheduledStart() { return scheduledStart; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getRecordingUrl() { return recordingUrl; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
