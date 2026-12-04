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
    @Column(name = "relationship_type", nullable = false, length = 24)
    private String relationshipType = "PREREQUISITE";

    protected CoursePrerequisite() {}
    public CoursePrerequisite(UUID courseUnitId, UUID prerequisiteCourseId) {
        this(courseUnitId, prerequisiteCourseId, "PREREQUISITE");
    }
    public CoursePrerequisite(UUID courseUnitId, UUID prerequisiteCourseId, String relationshipType) {
        this.courseUnitId = courseUnitId;
        this.prerequisiteCourseId = prerequisiteCourseId;
        this.relationshipType = relationshipType;
    }
    public UUID getCourseUnitId() { return courseUnitId; }
    public UUID getPrerequisiteCourseId() { return prerequisiteCourseId; }
    public String getRelationshipType() { return relationshipType; }
}
