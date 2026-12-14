package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "academic_improvement_plans")
public class AcademicImprovementPlan extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "probation_record_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID probationRecordId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "action_plan", nullable = false, length = 2000)
    private String planDetails;

    @Column(length = 1000)
    private String targets;

    @Column(name = "mentor_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID mentorId;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "due_on")
    private LocalDate reviewDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AcademicImprovementPlan() {}

    public AcademicImprovementPlan(UUID studentId, UUID probationRecordId, UUID academicPeriodId,
                                   String planDetails, String targets, UUID mentorId, LocalDate reviewDate) {
        this.studentId = studentId;
        this.probationRecordId = probationRecordId;
        this.academicPeriodId = academicPeriodId;
        this.planDetails = planDetails;
        this.targets = targets;
        this.mentorId = mentorId;
        this.reviewDate = reviewDate;
    }

    public void updatePlan(String status, String planDetails, String targets, LocalDate reviewDate) {
        if (status != null) this.status = status;
        if (planDetails != null) this.planDetails = planDetails;
        if (targets != null) this.targets = targets;
        if (reviewDate != null) this.reviewDate = reviewDate;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getProbationRecordId() { return probationRecordId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getPlanDetails() { return planDetails; }
    public String getTargets() { return targets; }
    public UUID getMentorId() { return mentorId; }
    public String getStatus() { return status; }
    public LocalDate getReviewDate() { return reviewDate; }
    public Instant getCreatedAt() { return createdAt; }
}
