package com.server.TIMS.enterprise.domain;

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
@Table(name = "lms_assignments")
public class LmsAssignment extends InstitutionScopedEntity {
    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(length = 1000)
    private String description;
    @Column(name = "max_score", nullable = false, precision = 7, scale = 2)
    private BigDecimal maxScore = new BigDecimal("100.00");
    @Column(name = "due_at", nullable = false)
    private LocalDate dueAt;
    @Column(nullable = false)
    private boolean published = true;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LmsAssignment() {}

    public LmsAssignment(UUID courseUnitId, UUID academicPeriodId, String title, String description,
                         BigDecimal maxScore, LocalDate dueAt) {
        this.courseUnitId = courseUnitId;
        this.academicPeriodId = academicPeriodId;
        this.title = title;
        this.description = description;
        this.maxScore = maxScore == null ? new BigDecimal("100.00") : maxScore;
        this.dueAt = dueAt;
    }

    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public BigDecimal getMaxScore() { return maxScore; }
    public LocalDate getDueAt() { return dueAt; }
    public boolean isPublished() { return published; }
    public Instant getCreatedAt() { return createdAt; }
}
