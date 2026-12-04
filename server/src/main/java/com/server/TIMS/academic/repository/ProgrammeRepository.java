package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.Programme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Programme> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Programme> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<Programme> findAllByInstitutionId(UUID institutionId);
    List<Programme> findAllByInstitutionIdOrderByCodeAsc(UUID institutionId);
    List<Programme> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    boolean existsByInstitutionIdAndDepartmentIdAndActiveTrue(UUID institutionId, UUID departmentId);
}
