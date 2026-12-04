package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_complaints")
public class StudentComplaint extends InstitutionScopedEntity {
    @Column(name = "ticket_reference", nullable = false, length = 60)
    private String ticketReference;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 1200)
    private String description;

    @Column(name = "assigned_unit", length = 120)
    private String assignedUnit;

    @Column(name = "resolution_notes", length = 800)
    private String resolutionNotes;

    @Column(nullable = false, length = 40)
    private String status = "SUBMITTED";

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudentComplaint() {}

    public StudentComplaint(String ticketReference, UUID studentId, String category, String subject, String description) {
        this.ticketReference = ticketReference;
        this.studentId = studentId;
        this.category = category;
        this.subject = subject;
        this.description = description;
    }

    public void resolve(String status, String assignedUnit, String resolutionNotes) {
        this.status = status;
        if (assignedUnit != null && !assignedUnit.isBlank()) this.assignedUnit = assignedUnit;
        this.resolutionNotes = resolutionNotes;
        if ("RESOLVED".equals(status) || "CLOSED".equals(status)) {
            this.resolvedAt = Instant.now();
        }
    }

    public String getTicketReference() { return ticketReference; }
    public UUID getStudentId() { return studentId; }
    public String getCategory() { return category; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public String getAssignedUnit() { return assignedUnit; }
    public String getResolutionNotes() { return resolutionNotes; }
    public String getStatus() { return status; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
