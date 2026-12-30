package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.CourseUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

public interface CourseUnitRepository extends JpaRepository<CourseUnit, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<CourseUnit> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<CourseUnit> findAllByInstitutionId(UUID institutionId);
    List<CourseUnit> findAllByInstitutionIdAndProgrammeIdIn(
        UUID institutionId, java.util.Collection<UUID> programmeIds);
    long countByInstitutionId(UUID institutionId);
    @Query("""
        select count(course) from CourseUnit course
        where course.institutionId = :institutionId and course.programmeId in :programmeIds
        """)
    long countByInstitutionIdAndProgrammeIdIn(
        @Param("institutionId") UUID institutionId,
        @Param("programmeIds") Collection<UUID> programmeIds);
    List<CourseUnit> findAllByInstitutionIdOrderByCodeAsc(UUID institutionId);
    List<CourseUnit> findAllByInstitutionIdAndIdIn(UUID institutionId, Collection<UUID> ids);
}
