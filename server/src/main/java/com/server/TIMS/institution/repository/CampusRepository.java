package com.server.TIMS.institution.repository;

import com.server.TIMS.institution.domain.Campus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampusRepository extends JpaRepository<Campus, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Campus> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<Campus> findAllByInstitutionId(UUID institutionId);
    List<Campus> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    long countByInstitutionId(UUID institutionId);
}
