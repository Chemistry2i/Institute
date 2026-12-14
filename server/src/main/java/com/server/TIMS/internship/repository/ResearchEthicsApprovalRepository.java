package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.ResearchEthicsApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResearchEthicsApprovalRepository extends JpaRepository<ResearchEthicsApproval, UUID> {
    List<ResearchEthicsApproval> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResearchEthicsApproval> findAllByInstitutionIdAndProjectId(UUID institutionId, UUID projectId);
    Optional<ResearchEthicsApproval> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
