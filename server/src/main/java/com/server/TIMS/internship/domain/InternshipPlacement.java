package com.server.TIMS.internship.domain;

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
@Table(name = "internship_placements", uniqueConstraints = {
    @UniqueConstraint(name = "uq_internship_placements_tenant_id", columnNames = {"institution_id", "id"}),
    @UniqueConstraint(name = "uq_internship_placements_student_period",
        columnNames = {"institution_id", "student_id", "academic_period_id"})
})
public class InternshipPlacement extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String reference;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "host_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID hostId;
    @Column(nullable = false, length = 160)
    private String position;
    @Column(nullable = false, length = 2000)
    private String learningObjectives;
    @Column(name = "faculty_supervisor_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID facultySupervisorId;
    @Column(name = "industry_supervisor_name", length = 120)
    private String industrySupervisorName;
    @Column(name = "industry_supervisor_email", length = 180)
    private String industrySupervisorEmail;
    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;
    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InternshipPlacementStatus status = InternshipPlacementStatus.REQUESTED;
    @Column(name = "decision_note", length = 1000)
    private String decisionNote;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected InternshipPlacement() {}

    public InternshipPlacement(String reference, UUID studentId, UUID academicPeriodId, UUID hostId,
                               String position, String learningObjectives, LocalDate startsOn, LocalDate endsOn) {
        this.reference = reference;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.hostId = hostId;
        this.position = position;
        this.learningObjectives = learningObjectives;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public String getReference() { return reference; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getHostId() { return hostId; }
    public String getPosition() { return position; }
    public String getLearningObjectives() { return learningObjectives; }
    public UUID getFacultySupervisorId() { return facultySupervisorId; }
    public String getIndustrySupervisorName() { return industrySupervisorName; }
    public String getIndustrySupervisorEmail() { return industrySupervisorEmail; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public InternshipPlacementStatus getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }

    public void update(UUID hostId, String position, String objectives, LocalDate startsOn, LocalDate endsOn,
                       String industrySupervisorName, String industrySupervisorEmail) {
        this.hostId = hostId;
        this.position = position;
        this.learningObjectives = objectives;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.industrySupervisorName = industrySupervisorName;
        this.industrySupervisorEmail = industrySupervisorEmail;
    }

    public void assignSupervisor(UUID supervisorId) { this.facultySupervisorId = supervisorId; }

    public void decide(InternshipPlacementStatus status, String note, UUID reviewerId) {
        if (this.status != InternshipPlacementStatus.REQUESTED && this.status != InternshipPlacementStatus.MATCHED) {
            throw new IllegalArgumentException("Only requested or matched placements can be reviewed");
        }
        if (status != InternshipPlacementStatus.APPROVED && status != InternshipPlacementStatus.REJECTED) {
            throw new IllegalArgumentException("Placement decision must approve or reject");
        }
        this.status = status;
        this.decisionNote = note;
        this.reviewedBy = reviewerId;
        this.reviewedAt = Instant.now();
    }

    public void changeStatus(InternshipPlacementStatus status) {
        if (this.status == InternshipPlacementStatus.REJECTED || this.status == InternshipPlacementStatus.WITHDRAWN
            || this.status == InternshipPlacementStatus.COMPLETED) {
            throw new IllegalArgumentException("Closed placements cannot be changed");
        }
        if (status != InternshipPlacementStatus.MATCHED && status != InternshipPlacementStatus.ACTIVE
            && status != InternshipPlacementStatus.COMPLETED) {
            throw new IllegalArgumentException("Unsupported placement status transition");
        }
        if (status == InternshipPlacementStatus.MATCHED && this.status != InternshipPlacementStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested placements can be matched");
        }
        if (status == InternshipPlacementStatus.ACTIVE && this.status != InternshipPlacementStatus.APPROVED) {
            throw new IllegalArgumentException("Only approved placements can be started");
        }
        if (status == InternshipPlacementStatus.COMPLETED && this.status != InternshipPlacementStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active placements can be completed");
        }
        this.status = status;
    }

    public void withdraw() {
        if (status != InternshipPlacementStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested placements can be withdrawn");
        }
        status = InternshipPlacementStatus.WITHDRAWN;
    }
}
