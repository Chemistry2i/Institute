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
@Table(name = "retake_registrations")
public class RetakeRegistration extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "exam_type", nullable = false, length = 30)
    private String examType;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber = 2;

    @Column(name = "fee_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal feeAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 40)
    private String status = "REGISTERED";

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RetakeRegistration() {}

    public RetakeRegistration(UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                              String examType, int attemptNumber, BigDecimal feeAmount, String notes) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.examType = examType;
        this.attemptNumber = attemptNumber;
        this.feeAmount = feeAmount == null ? BigDecimal.ZERO : feeAmount;
        this.notes = notes;
    }

    public void updateStatus(String status, String notes) {
        this.status = status;
        if (notes != null) this.notes = notes;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getExamType() { return examType; }
    public int getAttemptNumber() { return attemptNumber; }
    public BigDecimal getFeeAmount() { return feeAmount; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
