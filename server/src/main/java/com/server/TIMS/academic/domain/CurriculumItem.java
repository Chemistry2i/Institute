package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "curriculum_items")
public class CurriculumItem extends InstitutionScopedEntity {
    @Column(name = "curriculum_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID curriculumId;
    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;
    @Column(name = "year_level", nullable = false)
    private int yearLevel;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Semester semester;
    @Enumerated(EnumType.STRING)
    @Column(name = "requirement_type", nullable = false, length = 20)
    private CurriculumRequirementType requirementType;

    protected CurriculumItem() {}
    public CurriculumItem(UUID curriculumId, UUID courseUnitId, int yearLevel, Semester semester, CurriculumRequirementType requirementType) {
        this.curriculumId = curriculumId;
        this.courseUnitId = courseUnitId;
        this.yearLevel = yearLevel;
        this.semester = semester;
        this.requirementType = requirementType;
    }
    public UUID getCurriculumId() { return curriculumId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public int getYearLevel() { return yearLevel; }
    public Semester getSemester() { return semester; }
    public CurriculumRequirementType getRequirementType() { return requirementType; }
}
