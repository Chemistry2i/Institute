package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.SponsorshipAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SponsorshipAllocationRepository extends JpaRepository<SponsorshipAllocation, UUID> {
    Optional<SponsorshipAllocation> findByInstitutionIdAndSponsorshipIdAndStudentIdAndAcademicPeriodId(
            UUID institutionId, UUID sponsorshipId, UUID studentId, UUID academicPeriodId);
    List<SponsorshipAllocation> findAllByInstitutionIdAndSponsorshipId(UUID institutionId, UUID sponsorshipId);
    List<SponsorshipAllocation> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<SponsorshipAllocation> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<SponsorshipAllocation> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<SponsorshipAllocation> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<SponsorshipAllocation> findAllByInstitutionId(UUID institutionId);
}