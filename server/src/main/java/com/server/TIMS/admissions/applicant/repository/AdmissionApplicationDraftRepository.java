package com.server.TIMS.admissions.applicant.repository;

import com.server.TIMS.admissions.applicant.domain.AdmissionApplicationDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdmissionApplicationDraftRepository extends JpaRepository<AdmissionApplicationDraft, UUID> {
    Optional<AdmissionApplicationDraft> findByInstitutionIdAndApplicantAccountId(UUID institutionId, UUID applicantAccountId);
    void deleteByInstitutionIdAndApplicantAccountId(UUID institutionId, UUID applicantAccountId);
}
