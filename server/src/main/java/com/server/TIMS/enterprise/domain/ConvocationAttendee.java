package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "convocation_attendees", uniqueConstraints = {
    @UniqueConstraint(name = "uq_convocation_attendee", columnNames = {"institution_id", "event_id", "candidate_id"}),
    @UniqueConstraint(name = "uq_convocation_ticket", columnNames = {"institution_id", "ticket_code"})
})
public class ConvocationAttendee extends InstitutionScopedEntity {
    @Column(name = "event_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID eventId;

    @Column(name = "candidate_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID candidateId;

    @Column(name = "guest_tickets", nullable = false)
    private int guestTickets;

    @Column(name = "gown_size", length = 12)
    private String gownSize;

    @Column(name = "gown_status", nullable = false, length = 16)
    private String gownStatus = "NOT_REQUESTED";

    @Column(name = "seat_number", nullable = false, length = 24)
    private String seatNumber;

    @Column(name = "award_classification", nullable = false, length = 80)
    private String awardClassification;

    @Column(name = "ticket_code", nullable = false, length = 36)
    private String ticketCode;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ConvocationAttendee() {}

    public ConvocationAttendee(UUID eventId, UUID candidateId, int guestTickets, String gownSize,
                               String seatNumber, String awardClassification, String ticketCode) {
        this.eventId = eventId;
        this.candidateId = candidateId;
        this.guestTickets = guestTickets;
        this.gownSize = gownSize;
        this.seatNumber = seatNumber;
        this.awardClassification = awardClassification;
        this.ticketCode = ticketCode;
        this.gownStatus = gownSize == null || gownSize.isBlank() ? "NOT_REQUESTED" : "REQUESTED";
    }

    public UUID getEventId() { return eventId; }
    public UUID getCandidateId() { return candidateId; }
    public int getGuestTickets() { return guestTickets; }
    public String getGownSize() { return gownSize; }
    public String getGownStatus() { return gownStatus; }
    public String getSeatNumber() { return seatNumber; }
    public String getAwardClassification() { return awardClassification; }
    public String getTicketCode() { return ticketCode; }
    public Instant getCheckedInAt() { return checkedInAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateGownStatus(String status) {
        if ("ISSUED".equals(status) && !"REQUESTED".equals(gownStatus)) {
            throw new IllegalStateException("Only a requested gown can be issued");
        }
        if ("RETURNED".equals(status) && !"ISSUED".equals(gownStatus)) {
            throw new IllegalStateException("Only an issued gown can be returned");
        }
        if (!"ISSUED".equals(status) && !"RETURNED".equals(status)) {
            throw new IllegalArgumentException("Gown status must be ISSUED or RETURNED");
        }
        gownStatus = status;
    }

    public void checkIn() {
        if (checkedInAt != null) throw new IllegalStateException("Attendee has already checked in");
        checkedInAt = Instant.now();
    }
}
