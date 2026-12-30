package com.server.TIMS.identity.domain;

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
@Table(name = "staff_leadership_appointments")
public class StaffLeadershipAppointment extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private StaffLeadershipPosition position;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "programme_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "campus_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID campusId;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(nullable = false)
    private boolean acting;

    @Column(name = "appointment_reason", nullable = false, length = 500)
    private String appointmentReason;

    @Column(name = "appointment_reference", length = 100)
    private String appointmentReference;

    @Column(name = "appointed_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID appointedBy;

    @Column(name = "appointed_at", nullable = false)
    private Instant appointedAt = Instant.now();

    @Column(name = "ended_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID endedBy;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "end_reason", length = 500)
    private String endReason;

    protected StaffLeadershipAppointment() {}

    public StaffLeadershipAppointment(UUID accountId, StaffLeadershipPosition position, UUID academicUnitId,
                                      UUID programmeId, UUID campusId, LocalDate startsOn, boolean acting,
                                      String appointmentReason, String appointmentReference, UUID appointedBy) {
        this.accountId = accountId;
        this.position = position;
        this.academicUnitId = academicUnitId;
        this.programmeId = programmeId;
        this.campusId = campusId;
        this.startsOn = startsOn;
        this.acting = acting;
        this.appointmentReason = appointmentReason;
        this.appointmentReference = appointmentReference;
        this.appointedBy = appointedBy;
    }

    public UUID getAccountId() { return accountId; }
    public StaffLeadershipPosition getPosition() { return position; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getProgrammeId() { return programmeId; }
    public UUID getCampusId() { return campusId; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public boolean isActing() { return acting; }
    public String getAppointmentReason() { return appointmentReason; }
    public String getAppointmentReference() { return appointmentReference; }
    public UUID getAppointedBy() { return appointedBy; }
    public Instant getAppointedAt() { return appointedAt; }
    public UUID getEndedBy() { return endedBy; }
    public Instant getEndedAt() { return endedAt; }
    public String getEndReason() { return endReason; }

    public boolean isActiveOn(LocalDate date) {
        return !startsOn.isAfter(date) && (endsOn == null || !endsOn.isBefore(date));
    }

    public void end(LocalDate endsOn, String reason, UUID actorId) {
        if (this.endedAt != null) {
            throw new IllegalArgumentException("Leadership appointment has already ended");
        }
        if (endsOn.isBefore(startsOn)) {
            throw new IllegalArgumentException("Appointment end date cannot be before its start date");
        }
        this.endsOn = endsOn;
        this.endReason = reason;
        this.endedBy = actorId;
        this.endedAt = Instant.now();
    }

    public boolean isActive() {
        LocalDate today = LocalDate.now();
        return isActiveOn(today);
    }
}
