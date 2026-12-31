package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.CurriculumVersion;
import com.server.TIMS.academic.domain.CurriculumStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CurriculumVersionRepository extends JpaRepository<CurriculumVersion, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<CurriculumVersion> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<CurriculumVersion> findAllByInstitutionId(UUID institutionId);
    Optional<CurriculumVersion> findFirstByInstitutionIdAndProgrammeIdAndStatusOrderByLockedAtDesc(
        UUID institutionId, UUID programmeId, CurriculumStatus status);
}
