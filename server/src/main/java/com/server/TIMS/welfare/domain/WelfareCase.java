package com.server.TIMS.welfare.domain;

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
import java.util.UUID;

@Entity
@Table(name = "welfare_cases", uniqueConstraints = {
    @UniqueConstraint(name = "uq_welfare_cases_tenant_id", columnNames = {"institution_id", "id"}),
    @UniqueConstraint(name = "uq_welfare_cases_reference", columnNames = {"institution_id", "reference"})
})
public class WelfareCase extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String reference;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 180)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private WelfareCaseCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WelfarePriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WelfareCaseStatus status = WelfareCaseStatus.OPEN;

    @Column(name = "student_description", nullable = false, columnDefinition = "TEXT")
    private String studentDescription;

    @Column(name = "internal_notes", nullable = false, columnDefinition = "TEXT")
    private String internalNotes = "";

    @Column(name = "resolution_note", length = 1200)
    private String resolutionNote;

    @Column(name = "assigned_staff_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedStaffId;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "escalation_count", nullable = false)
    private int escalationCount;

    @Column(name = "last_escalated_at")
    private Instant lastEscalatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WelfareCase() {}

    public WelfareCase(String reference, UUID studentId, String title, WelfareCaseCategory category,
                       WelfarePriority priority, String studentDescription, String internalNotes,
                       UUID assignedStaffId, UUID createdBy) {
        this.reference = reference;
        this.studentId = studentId;
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.studentDescription = studentDescription;
        this.internalNotes = internalNotes;
        this.assignedStaffId = assignedStaffId;
        this.createdBy = createdBy;
    }

    public String getReference() { return reference; }
    public UUID getStudentId() { return studentId; }
    public String getTitle() { return title; }
    public WelfareCaseCategory getCategory() { return category; }
    public WelfarePriority getPriority() { return priority; }
    public WelfareCaseStatus getStatus() { return status; }
    public String getStudentDescription() { return studentDescription; }
    public String getInternalNotes() { return internalNotes; }
    public String getResolutionNote() { return resolutionNote; }
    public UUID getAssignedStaffId() { return assignedStaffId; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public int getEscalationCount() { return escalationCount; }
    public Instant getLastEscalatedAt() { return lastEscalatedAt; }

    public void escalate() {
        if (status == WelfareCaseStatus.CLOSED || status == WelfareCaseStatus.RESOLVED) {
            throw new IllegalArgumentException("Only unresolved welfare cases can be escalated");
        }
        if (priority == WelfarePriority.LOW) priority = WelfarePriority.NORMAL;
        else if (priority == WelfarePriority.NORMAL) priority = WelfarePriority.HIGH;
        else if (priority == WelfarePriority.HIGH) priority = WelfarePriority.URGENT;
        escalationCount++;
        lastEscalatedAt = Instant.now();
        updatedAt = lastEscalatedAt;
    }

    public void update(String title, WelfareCaseCategory category, WelfarePriority priority,
                       String studentDescription, String internalNotes, UUID assignedStaffId) {
        if (status == WelfareCaseStatus.CLOSED) {
            throw new IllegalArgumentException("Closed welfare cases cannot be edited");
        }
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.studentDescription = studentDescription;
        this.internalNotes = internalNotes;
        this.assignedStaffId = assignedStaffId;
        this.updatedAt = Instant.now();
    }

    public void changeStatus(WelfareCaseStatus next, String resolutionNote) {
        if (status == WelfareCaseStatus.CLOSED) {
            throw new IllegalArgumentException("Closed welfare cases cannot be changed");
        }
        if (next == WelfareCaseStatus.CLOSED && status != WelfareCaseStatus.RESOLVED) {
            throw new IllegalArgumentException("Resolve a welfare case before closing it");
        }
        if (next == WelfareCaseStatus.RESOLVED && (resolutionNote == null || resolutionNote.isBlank())) {
            throw new IllegalArgumentException("A resolution note is required");
        }
        this.status = next;
        this.resolutionNote = resolutionNote;
        this.updatedAt = Instant.now();
    }
}
