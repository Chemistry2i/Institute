package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "academic_work_plans")
public class AcademicWorkPlan extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "plan_type", nullable = false, length = 30)
    private String planType = "DEPARTMENT_PLAN";

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 2000)
    private String objectives;

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AcademicWorkPlan() {}

    public AcademicWorkPlan(UUID academicUnitId, UUID academicPeriodId, String planType,
                            String title, String objectives, UUID createdBy) {
        this.academicUnitId = academicUnitId;
        this.academicPeriodId = academicPeriodId;
        this.planType = planType;
        this.title = title;
        this.objectives = objectives;
        this.createdBy = createdBy;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getPlanType() { return planType; }
    public String getTitle() { return title; }
    public String getObjectives() { return objectives; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void changeStatus(String status) { this.status = status; }
}
