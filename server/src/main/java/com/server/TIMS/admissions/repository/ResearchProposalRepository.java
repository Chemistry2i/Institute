package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.ResearchProposal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ResearchProposalRepository extends JpaRepository<ResearchProposal, UUID> {
    List<ResearchProposal> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
EOF
echo done