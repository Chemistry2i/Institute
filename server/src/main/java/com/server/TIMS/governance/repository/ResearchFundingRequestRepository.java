package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ResearchFundingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResearchFundingRequestRepository extends JpaRepository<ResearchFundingRequest, UUID> {
    List<ResearchFundingRequest> findAllByInstitutionIdOrderBySubmittedOnDesc(UUID institutionId);
}
