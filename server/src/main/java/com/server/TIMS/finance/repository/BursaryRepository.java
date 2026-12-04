package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.Bursary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BursaryRepository extends JpaRepository<Bursary, UUID> {
    Optional<Bursary> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    List<Bursary> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    List<Bursary> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
}