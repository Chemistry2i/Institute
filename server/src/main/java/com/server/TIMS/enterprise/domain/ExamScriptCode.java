package com.server.TIMS.enterprise.domain;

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
@Table(name = "exam_script_codes")
public class ExamScriptCode extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "script_code", nullable = false, length = 40)
    private String scriptCode;
    @Column(name = "anonymous_mark", precision = 7, scale = 2)
    private BigDecimal anonymousMark;
    @Column(nullable = false, length = 30)
    private String status = "ISSUED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExamScriptCode() {}

    public ExamScriptCode(UUID academicPeriodId, UUID courseUnitId, UUID studentId, String scriptCode) {
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.studentId = studentId;
        this.scriptCode = scriptCode;
    }

    public void recordMark(BigDecimal mark) {
        this.anonymousMark = mark;
        this.status = "MARKED";
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getStudentId() { return studentId; }
    public String getScriptCode() { return scriptCode; }
    public BigDecimal getAnonymousMark() { return anonymousMark; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
