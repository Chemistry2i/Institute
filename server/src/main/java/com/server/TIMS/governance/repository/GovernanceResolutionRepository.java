package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.GovernanceResolution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GovernanceResolutionRepository extends JpaRepository<GovernanceResolution, UUID> {
    List<GovernanceResolution> findAllByInstitutionIdAndMeetingIdOrderByResolutionNumberAsc(UUID institutionId, UUID meetingId);
    List<GovernanceResolution> findAllByInstitutionIdOrderByDueOnAsc(UUID institutionId);
    Optional<GovernanceResolution> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
