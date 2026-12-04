package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "academic_probation_records")
public class AcademicProbationRecord extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal gpa;

    @Column(nullable = false, length = 40)
    private String standing;

    @Column(name = "improvement_plan", length = 1000)
    private String improvementPlan;

    @Column(nullable = false, length = 40)
    private String status = "ACTIVE";

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AcademicProbationRecord() {}

    public AcademicProbationRecord(UUID studentId, UUID academicPeriodId, BigDecimal gpa,
                                   String standing, String improvementPlan, String notes) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.gpa = gpa;
        this.standing = standing;
        this.improvementPlan = improvementPlan;
        this.notes = notes;
    }

    public void updateStanding(String standing, String status, String improvementPlan, String notes) {
        if (standing != null) this.standing = standing;
        if (status != null) this.status = status;
        if (improvementPlan != null) this.improvementPlan = improvementPlan;
        if (notes != null) this.notes = notes;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getGpa() { return gpa; }
    public String getStanding() { return standing; }
    public String getImprovementPlan() { return improvementPlan; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
