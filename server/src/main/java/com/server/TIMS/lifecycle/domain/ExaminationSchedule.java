package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "examination_schedules")
public class ExaminationSchedule extends InstitutionScopedEntity {
    @Column(name = "examination_session_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationSessionId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "venue_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID venueId;

    @Column(name = "scheduled_start", nullable = false)
    private LocalDateTime scheduledStart;

    @Column(name = "scheduled_end", nullable = false)
    private LocalDateTime scheduledEnd;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "invigilator_ids", length = 1000)
    private String invigilatorIdsCsv;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationSchedule() {}

    public ExaminationSchedule(UUID examinationSessionId, UUID courseUnitId, UUID venueId,
                               LocalDateTime scheduledStart, LocalDateTime scheduledEnd,
                               int durationMinutes, String invigilatorIdsCsv, UUID createdBy) {
        this.examinationSessionId = examinationSessionId;
        this.courseUnitId = courseUnitId;
        this.venueId = venueId;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.durationMinutes = durationMinutes;
        this.invigilatorIdsCsv = invigilatorIdsCsv;
        this.createdBy = createdBy;
    }

    public UUID getExaminationSessionId() { return examinationSessionId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getVenueId() { return venueId; }
    public LocalDateTime getScheduledStart() { return scheduledStart; }
    public LocalDateTime getScheduledEnd() { return scheduledEnd; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getInvigilatorIdsCsv() { return invigilatorIdsCsv; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void setStatus(String status) { this.status = status; }
}