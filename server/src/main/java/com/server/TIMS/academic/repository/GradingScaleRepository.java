package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.GradingScale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GradingScaleRepository extends JpaRepository<GradingScale, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<GradingScale> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<GradingScale> findAllByInstitutionId(UUID institutionId);
}
