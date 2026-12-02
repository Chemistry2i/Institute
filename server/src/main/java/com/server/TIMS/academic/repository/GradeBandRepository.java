package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.GradeBand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GradeBandRepository extends JpaRepository<GradeBand, UUID> {
    List<GradeBand> findAllByInstitutionIdAndGradingScaleId(UUID institutionId, UUID gradingScaleId);
    void deleteAllByInstitutionIdAndGradingScaleId(UUID institutionId, UUID gradingScaleId);
}
