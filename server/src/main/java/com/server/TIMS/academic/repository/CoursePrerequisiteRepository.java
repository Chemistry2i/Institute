package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.CoursePrerequisite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CoursePrerequisiteRepository extends JpaRepository<CoursePrerequisite, UUID> {
    List<CoursePrerequisite> findAllByInstitutionIdAndCourseUnitId(UUID institutionId, UUID courseUnitId);
    List<CoursePrerequisite> findAllByInstitutionIdAndCourseUnitIdAndRelationshipType(
        UUID institutionId, UUID courseUnitId, String relationshipType);
    void deleteAllByInstitutionIdAndCourseUnitId(UUID institutionId, UUID courseUnitId);
    void deleteAllByInstitutionIdAndCourseUnitIdAndRelationshipType(
        UUID institutionId, UUID courseUnitId, String relationshipType);
}
