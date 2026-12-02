package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicUnitRepository extends JpaRepository<AcademicUnit, UUID> {
    boolean existsByInstitutionIdAndTypeAndCodeIgnoreCase(UUID institutionId, AcademicUnitType type, String code);
    boolean existsByInstitutionIdAndParentUnitIdAndActiveTrue(UUID institutionId, UUID parentUnitId);
    Optional<AcademicUnit> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AcademicUnit> findAllByInstitutionIdOrderByTypeAscCodeAsc(UUID institutionId);
    List<AcademicUnit> findAllByInstitutionIdAndTypeOrderByCodeAsc(UUID institutionId, AcademicUnitType type);
}
