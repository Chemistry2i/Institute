package com.server.TIMS.accommodation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "room_allocations", uniqueConstraints = {
    @UniqueConstraint(name = "uq_room_allocations_tenant_id", columnNames = {"institution_id", "id"}),
    @UniqueConstraint(name = "uq_room_allocations_application", columnNames = {"institution_id", "application_id"}),
    @UniqueConstraint(name = "uq_room_allocations_student_period",
        columnNames = {"institution_id", "student_id", "academic_period_id"}),
    @UniqueConstraint(name = "uq_room_allocations_invoice", columnNames = {"institution_id", "invoice_id"})
})
public class RoomAllocation extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "room_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID roomId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "invoice_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID invoiceId;
    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;
    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomAllocationStatus status = RoomAllocationStatus.RESERVED;
    @Column(name = "allocated_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID allocatedBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RoomAllocation() {}

    public RoomAllocation(UUID applicationId, UUID roomId, UUID studentId, UUID academicPeriodId,
                          LocalDate checkInDate, LocalDate checkOutDate, UUID allocatedBy) {
        this.applicationId = applicationId;
        this.roomId = roomId;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.allocatedBy = allocatedBy;
    }

    public UUID getApplicationId() { return applicationId; }
    public UUID getRoomId() { return roomId; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getInvoiceId() { return invoiceId; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public RoomAllocationStatus getStatus() { return status; }
    public UUID getAllocatedBy() { return allocatedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void linkInvoice(UUID invoiceId) {
        if (invoiceId == null) throw new IllegalArgumentException("Invoice is required");
        this.invoiceId = invoiceId;
    }

    public void checkIn() {
        if (status != RoomAllocationStatus.RESERVED) throw new IllegalArgumentException("Only reserved residents can check in");
        status = RoomAllocationStatus.CHECKED_IN;
    }

    public void checkOut() {
        if (status != RoomAllocationStatus.CHECKED_IN) throw new IllegalArgumentException("Only checked-in residents can check out");
        status = RoomAllocationStatus.CHECKED_OUT;
    }

    public void cancel() {
        if (status != RoomAllocationStatus.RESERVED) throw new IllegalArgumentException("Only reserved allocations can be cancelled");
        status = RoomAllocationStatus.CANCELLED;
    }
}
