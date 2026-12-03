package com.server.TIMS.welfare.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "welfare_appointments")
public class WelfareAppointment extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(nullable = false, length = 24)
    private String appointmentType;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    @Column(name = "student_note", nullable = false, length = 1000)
    private String studentNote;

    @Column(name = "staff_note", nullable = false, length = 1000)
    private String staffNote = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WelfareAppointmentStatus status = WelfareAppointmentStatus.REQUESTED;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WelfareAppointment() {}

    public WelfareAppointment(UUID caseId, String appointmentType, Instant startsAt, Instant endsAt,
                              UUID staffAccountId, String studentNote, UUID createdBy) {
        this.caseId = caseId;
        this.appointmentType = appointmentType;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.staffAccountId = staffAccountId;
        this.studentNote = studentNote;
        this.createdBy = createdBy;
    }

    public UUID getCaseId() { return caseId; }
    public String getAppointmentType() { return appointmentType; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public String getStudentNote() { return studentNote; }
    public String getStaffNote() { return staffNote; }
    public WelfareAppointmentStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(Instant startsAt, Instant endsAt, UUID staffAccountId,
                       WelfareAppointmentStatus status, String staffNote) {
        if (status == WelfareAppointmentStatus.REQUESTED && staffAccountId != null) {
            throw new IllegalArgumentException("A requested appointment cannot have a confirmed counsellor");
        }
        if (status == WelfareAppointmentStatus.CONFIRMED && staffAccountId == null) {
            throw new IllegalArgumentException("A confirmed appointment must have an assigned counsellor");
        }
        if (this.status == WelfareAppointmentStatus.COMPLETED || this.status == WelfareAppointmentStatus.CANCELLED
            || this.status == WelfareAppointmentStatus.NO_SHOW) {
            throw new IllegalArgumentException("Completed or cancelled appointments cannot be changed");
        }
        boolean validTransition = switch (this.status) {
            case REQUESTED -> status == WelfareAppointmentStatus.REQUESTED
                || status == WelfareAppointmentStatus.CONFIRMED || status == WelfareAppointmentStatus.CANCELLED;
            case CONFIRMED -> status == WelfareAppointmentStatus.CONFIRMED
                || status == WelfareAppointmentStatus.COMPLETED || status == WelfareAppointmentStatus.CANCELLED
                || status == WelfareAppointmentStatus.NO_SHOW;
            default -> false;
        };
        if (!validTransition) throw new IllegalArgumentException("Unsupported welfare appointment status transition");
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.staffAccountId = staffAccountId;
        this.status = status;
        this.staffNote = staffNote;
    }
}
