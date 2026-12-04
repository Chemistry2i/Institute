package com.server.TIMS.library.domain;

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
@Table(name = "library_reservations")
public class LibraryReservation extends InstitutionScopedEntity {
    @Column(name = "catalogue_item_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID catalogueItemId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "copy_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID copyId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LibraryReservationStatus status = LibraryReservationStatus.PENDING;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "ready_at")
    private Instant readyAt;

    @Column(name = "fulfilled_at")
    private Instant fulfilledAt;

    @Column(name = "ready_notification_sent_at")
    private Instant readyNotificationSentAt;

    @Column(name = "pickup_reminder_sent_at")
    private Instant pickupReminderSentAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected LibraryReservation() {}

    public LibraryReservation(UUID catalogueItemId, UUID studentId, Instant expiresAt) {
        this.catalogueItemId = catalogueItemId;
        this.studentId = studentId;
        this.expiresAt = expiresAt;
    }

    public UUID getCatalogueItemId() { return catalogueItemId; }
    public UUID getStudentId() { return studentId; }
    public UUID getCopyId() { return copyId; }
    public LibraryReservationStatus getStatus() { return status; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getReadyAt() { return readyAt; }
    public Instant getFulfilledAt() { return fulfilledAt; }
    public Instant getReadyNotificationSentAt() { return readyNotificationSentAt; }
    public Instant getPickupReminderSentAt() { return pickupReminderSentAt; }
    public Instant getCancelledAt() { return cancelledAt; }

    public void markReady(UUID copyId, int pickupWindowHours) {
        this.copyId = copyId;
        status = LibraryReservationStatus.READY;
        readyAt = Instant.now();
        expiresAt = readyAt.plusSeconds(pickupWindowHours * 3600L);
    }

    public void markReadyNotificationSent() { readyNotificationSentAt = Instant.now(); }
    public void markPickupReminderSent() { pickupReminderSentAt = Instant.now(); }

    public void fulfill() {
        status = LibraryReservationStatus.FULFILLED;
        fulfilledAt = Instant.now();
    }

    public void cancel() {
        status = LibraryReservationStatus.CANCELLED;
        cancelledAt = Instant.now();
    }

    public void expire() {
        status = LibraryReservationStatus.EXPIRED;
        cancelledAt = Instant.now();
    }
}
