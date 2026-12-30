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
    long countByInstitutionIdAndType(UUID institutionId, AcademicUnitType type);
    long countByInstitutionIdAndTypeIn(UUID institutionId, java.util.Collection<AcademicUnitType> types);
    Optional<AcademicUnit> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AcademicUnit> findAllByInstitutionIdOrderByTypeAscCodeAsc(UUID institutionId);
    List<AcademicUnit> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    List<AcademicUnit> findAllByInstitutionIdAndTypeOrderByCodeAsc(UUID institutionId, AcademicUnitType type);
}
