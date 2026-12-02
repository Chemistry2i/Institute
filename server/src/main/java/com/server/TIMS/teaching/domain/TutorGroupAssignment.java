package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "tutor_group_assignments", uniqueConstraints = {
    @UniqueConstraint(name = "uq_tutor_group_assignment",
        columnNames = {"institution_id", "group_code", "tutor_account_id", "student_id"})
})
public class TutorGroupAssignment extends InstitutionScopedEntity {
    @Column(name = "group_code", nullable = false, length = 40)
    private String groupCode;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    @Column(name = "tutor_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID tutorAccountId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "assigned_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt = Instant.now();

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected TutorGroupAssignment() {}

    public TutorGroupAssignment(String groupCode, String groupName, UUID tutorAccountId,
                                UUID studentId, UUID assignedBy) {
        this.groupCode = Objects.requireNonNull(groupCode, "groupCode");
        this.groupName = Objects.requireNonNull(groupName, "groupName");
        this.tutorAccountId = Objects.requireNonNull(tutorAccountId, "tutorAccountId");
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        this.assignedBy = Objects.requireNonNull(assignedBy, "assignedBy");
    }

    public String getGroupCode() { return groupCode; }
    public String getGroupName() { return groupName; }
    public UUID getTutorAccountId() { return tutorAccountId; }
    public UUID getStudentId() { return studentId; }
    public UUID getAssignedBy() { return assignedBy; }
    public Instant getAssignedAt() { return assignedAt; }
    public boolean isActive() { return active; }
    public Instant getRevokedAt() { return revokedAt; }

    public void reactivate(String groupName, UUID actorId) {
        if (active) {
            throw new IllegalStateException("Tutor group assignment is already active");
        }
        this.groupName = Objects.requireNonNull(groupName, "groupName");
        this.assignedBy = Objects.requireNonNull(actorId, "actorId");
        this.assignedAt = Instant.now();
        this.active = true;
        this.revokedAt = null;
    }

    public void revoke() {
        if (!active) {
            throw new IllegalStateException("Tutor group assignment is already inactive");
        }
        this.active = false;
        this.revokedAt = Instant.now();
    }
}
