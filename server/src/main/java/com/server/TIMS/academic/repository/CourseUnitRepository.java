package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.CourseUnit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

public interface CourseUnitRepository extends JpaRepository<CourseUnit, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<CourseUnit> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<CourseUnit> findAllByInstitutionId(UUID institutionId);
    long countByInstitutionId(UUID institutionId);
    List<CourseUnit> findAllByInstitutionIdOrderByCodeAsc(UUID institutionId);
    List<CourseUnit> findAllByInstitutionIdAndIdIn(UUID institutionId, Collection<UUID> ids);
}
