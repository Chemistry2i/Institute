package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionEligibilityCriteria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdmissionEligibilityCriteriaRepository extends JpaRepository<AdmissionEligibilityCriteria, UUID> {
    Optional<AdmissionEligibilityCriteria> findByInstitutionIdAndIntakeAndProgrammeId(
        UUID institutionId, String intake, UUID programmeId);
}
