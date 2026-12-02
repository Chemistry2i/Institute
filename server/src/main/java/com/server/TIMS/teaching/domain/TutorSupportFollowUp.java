package com.server.TIMS.teaching.domain;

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
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "tutor_support_followups")
public class TutorSupportFollowUp extends InstitutionScopedEntity {
    @Column(name = "group_assignment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID groupAssignmentId;

    @Column(name = "tutor_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID tutorAccountId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(nullable = false, length = 120)
    private String subject;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TutorFollowUpStatus status = TutorFollowUpStatus.OPEN;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "completed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID completedBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "completion_note", length = 1000)
    private String completionNote;

    protected TutorSupportFollowUp() {}

    public TutorSupportFollowUp(UUID groupAssignmentId, UUID tutorAccountId, UUID studentId,
                                String subject, String summary, LocalDate dueDate, UUID createdBy) {
        this.groupAssignmentId = Objects.requireNonNull(groupAssignmentId, "groupAssignmentId");
        this.tutorAccountId = Objects.requireNonNull(tutorAccountId, "tutorAccountId");
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        this.subject = Objects.requireNonNull(subject, "subject");
        this.summary = Objects.requireNonNull(summary, "summary");
        this.dueDate = dueDate;
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
    }

    public UUID getGroupAssignmentId() { return groupAssignmentId; }
    public UUID getTutorAccountId() { return tutorAccountId; }
    public UUID getStudentId() { return studentId; }
    public String getSubject() { return subject; }
    public String getSummary() { return summary; }
    public LocalDate getDueDate() { return dueDate; }
    public TutorFollowUpStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getCompletedBy() { return completedBy; }
    public Instant getCompletedAt() { return completedAt; }
    public String getCompletionNote() { return completionNote; }

    public void complete(UUID actorId, String note) {
        if (status != TutorFollowUpStatus.OPEN) {
            throw new IllegalStateException("Only open tutor follow-ups can be completed");
        }
        this.status = TutorFollowUpStatus.COMPLETED;
        this.completedBy = Objects.requireNonNull(actorId, "actorId");
        this.completedAt = Instant.now();
        this.completionNote = Objects.requireNonNull(note, "note");
    }
}
