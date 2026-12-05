package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.Sponsorship;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SponsorshipRepository extends JpaRepository<Sponsorship, UUID> {
    Optional<Sponsorship> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<Sponsorship> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    List<Sponsorship> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    List<Sponsorship> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
}