package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

@Entity
@Table(name = "examination_permit_courses")
public class ExaminationPermitCourse extends InstitutionScopedEntity {
    @Column(name = "examination_permit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPermitId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "course_code", nullable = false, length = 30)
    private String courseCode;

    @Column(name = "course_name", nullable = false, length = 200)
    private String courseName;

    @Column(name = "credit_units") private Integer creditUnits;

    protected ExaminationPermitCourse() {}

    public ExaminationPermitCourse(UUID examinationPermitId, UUID courseUnitId,
                                   String courseCode, String courseName, Integer creditUnits) {
        this.examinationPermitId = examinationPermitId;
        this.courseUnitId = courseUnitId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.creditUnits = creditUnits;
    }

    public UUID getExaminationPermitId() { return examinationPermitId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getCourseCode() { return courseCode; }
    public String getCourseName() { return courseName; }
    public Integer getCreditUnits() { return creditUnits; }
}