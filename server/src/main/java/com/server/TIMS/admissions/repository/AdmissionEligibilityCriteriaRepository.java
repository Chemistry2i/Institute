package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionEligibilityCriteria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface AdmissionEligibilityCriteriaRepository extends JpaRepository<AdmissionEligibilityCriteria, UUID> {
    Optional<AdmissionEligibilityCriteria> findFirstByInstitutionIdAndIntakeAndProgrammeIdOrderByVersionDesc(
        UUID institutionId, String intake, UUID programmeId);
    Optional<AdmissionEligibilityCriteria> findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeOrderByVersionDesc(
        UUID institutionId, String intake, UUID programmeId, String admissionScheme);
    Optional<AdmissionEligibilityCriteria> findFirstByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
        UUID institutionId, String intake, UUID programmeId, String admissionScheme);
    List<AdmissionEligibilityCriteria> findAllByInstitutionIdAndIntakeAndProgrammeIdAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
        UUID institutionId, String intake, UUID programmeId, String admissionScheme);
    Optional<AdmissionEligibilityCriteria> findFirstByInstitutionIdAndIntakeAndProgrammeIdAndApprovedTrueOrderByVersionDesc(
        UUID institutionId, String intake, UUID programmeId);
    List<AdmissionEligibilityCriteria> findAllByInstitutionIdAndIntakeAndAdmissionSchemeAndApprovedTrueOrderByVersionDesc(
        UUID institutionId, String intake, String admissionScheme);
    List<AdmissionEligibilityCriteria> findAllByInstitutionIdAndIntakeOrderByVersionDesc(
        UUID institutionId, String intake);
}
