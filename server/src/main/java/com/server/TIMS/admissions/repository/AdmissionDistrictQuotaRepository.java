package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionDistrictQuota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionDistrictQuotaRepository extends JpaRepository<AdmissionDistrictQuota, UUID> {
    List<AdmissionDistrictQuota> findByInstitutionIdAndIntakeIgnoreCaseAndProgrammeIdAndActiveTrueOrderByDistrictAsc(
        UUID institutionId, String intake, UUID programmeId);

    List<AdmissionDistrictQuota> findByInstitutionIdOrderByIntakeDescDistrictAsc(UUID institutionId);

    Optional<AdmissionDistrictQuota> findByInstitutionIdAndIntakeIgnoreCaseAndProgrammeIdAndDistrictIgnoreCaseAndSponsorshipSchemeIgnoreCase(
        UUID institutionId, String intake, UUID programmeId, String district, String sponsorshipScheme);
}
