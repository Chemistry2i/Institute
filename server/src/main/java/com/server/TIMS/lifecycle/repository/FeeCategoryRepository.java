package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.FeeCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeCategoryRepository extends JpaRepository<FeeCategory, UUID> {
    List<FeeCategory> findAllByInstitutionIdOrderByCodeAsc(UUID institutionId);
    Optional<FeeCategory> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
}
