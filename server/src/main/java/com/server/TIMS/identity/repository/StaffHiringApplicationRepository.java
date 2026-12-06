package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffHiringApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffHiringApplicationRepository extends JpaRepository<StaffHiringApplication, UUID> {
    List<StaffHiringApplication> findAllByInstitutionIdOrderBySubmittedAtDesc(UUID institutionId);
    Optional<StaffHiringApplication> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<StaffHiringApplication> findByInstitutionIdAndOfferTokenHash(UUID institutionId, String offerTokenHash);
    Optional<StaffHiringApplication> findByInstitutionIdAndVacancyIdAndEmailIgnoreCase(
        UUID institutionId, UUID vacancyId, String email);
}
