package com.server.TIMS.lifecycle.domain;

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
@Table(name = "invigilation_assignments")
public class InvigilationAssignment extends InstitutionScopedEntity {
    @Column(name = "examination_schedule_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationScheduleId;

    @Column(name = "examination_session_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationSessionId;

    @Column(name = "staff_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    @Column(name = "venue_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID venueId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private InvigilationRole role;

    @Column(name = "assigned_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InvigilationAssignment() {}

    public InvigilationAssignment(UUID examinationScheduleId, UUID examinationSessionId,
                                  UUID staffAccountId, UUID venueId, InvigilationRole role, UUID assignedBy) {
        this.examinationScheduleId = examinationScheduleId;
        this.examinationSessionId = examinationSessionId;
        this.staffAccountId = staffAccountId;
        this.venueId = venueId;
        this.role = role;
        this.assignedBy = assignedBy;
    }

    public UUID getExaminationScheduleId() { return examinationScheduleId; }
    public UUID getExaminationSessionId() { return examinationSessionId; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public UUID getVenueId() { return venueId; }
    public InvigilationRole getRole() { return role; }
    public UUID getAssignedBy() { return assignedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
