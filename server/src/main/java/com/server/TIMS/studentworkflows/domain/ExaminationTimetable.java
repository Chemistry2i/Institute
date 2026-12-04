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
@Table(name = "examination_timetables")
public class ExaminationTimetable extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "exam_date", nullable = false)
    private LocalDate examDate;

    @Column(name = "start_time", nullable = false, length = 20)
    private String startTime;

    @Column(name = "end_time", nullable = false, length = 20)
    private String endTime;

    @Column(nullable = false, length = 160)
    private String venue;

    @Column(name = "invigilator_name", length = 160)
    private String invigilatorName;

    @Column(nullable = false, length = 40)
    private String status = "SCHEDULED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationTimetable() {}

    public ExaminationTimetable(UUID academicPeriodId, UUID courseUnitId, LocalDate examDate,
                                String startTime, String endTime, String venue, String invigilatorName) {
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.examDate = examDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.venue = venue;
        this.invigilatorName = invigilatorName;
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public LocalDate getExamDate() { return examDate; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getVenue() { return venue; }
    public String getInvigilatorName() { return invigilatorName; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
