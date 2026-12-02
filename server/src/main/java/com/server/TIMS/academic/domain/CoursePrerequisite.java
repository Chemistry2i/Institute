package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "course_prerequisites")
public class CoursePrerequisite extends InstitutionScopedEntity {
    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "prerequisite_course_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID prerequisiteCourseId;

    protected CoursePrerequisite() {}
    public CoursePrerequisite(UUID courseUnitId, UUID prerequisiteCourseId) {
        this.courseUnitId = courseUnitId;
        this.prerequisiteCourseId = prerequisiteCourseId;
    }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getPrerequisiteCourseId() { return prerequisiteCourseId; }
}
