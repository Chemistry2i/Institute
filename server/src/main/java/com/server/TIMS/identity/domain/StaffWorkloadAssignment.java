package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_workload_assignments")
public class StaffWorkloadAssignment extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(name = "assignment_title", nullable = false, length = 120)
    private String assignmentTitle;
    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;
    @Column(name = "course_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "workload_hours", nullable = false, precision = 7, scale = 2)
    private BigDecimal workloadHours;
    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;
    @Column(name = "ends_on")
    private LocalDate endsOn;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "assigned_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffWorkloadAssignment() {}

    public StaffWorkloadAssignment(UUID accountId, String assignmentTitle, UUID academicUnitId,
                                   UUID courseUnitId, UUID academicPeriodId, BigDecimal workloadHours,
                                   LocalDate startsOn, LocalDate endsOn, UUID assignedBy) {
        this.accountId = accountId;
        this.assignmentTitle = assignmentTitle;
        this.academicUnitId = academicUnitId;
        this.courseUnitId = courseUnitId;
        this.academicPeriodId = academicPeriodId;
        this.workloadHours = workloadHours;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.assignedBy = assignedBy;
    }

    public UUID getAccountId() { return accountId; }
    public String getAssignmentTitle() { return assignmentTitle; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getWorkloadHours() { return workloadHours; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public boolean isActive() { return active; }
    public UUID getAssignedBy() { return assignedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public void close() { active = false; }
}
