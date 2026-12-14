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
@Table(name = "supplementary_examinations")
public class SupplementaryExamination extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "examination_session_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationSessionId;

    @Column(length = 1000)
    private String reason;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SupplementaryExamination() {}

    public SupplementaryExamination(UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                                    UUID examinationSessionId, String reason, LocalDate scheduledDate) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.examinationSessionId = examinationSessionId;
        this.reason = reason;
        this.scheduledDate = scheduledDate;
    }

    public void reschedule(String status, LocalDate scheduledDate) {
        if (status != null) this.status = status;
        if (scheduledDate != null) this.scheduledDate = scheduledDate;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getExaminationSessionId() { return examinationSessionId; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public Instant getCreatedAt() { return createdAt; }
}
