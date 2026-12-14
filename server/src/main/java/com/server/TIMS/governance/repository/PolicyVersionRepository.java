package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.PolicyVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyVersionRepository extends JpaRepository<PolicyVersion, UUID> {
    List<PolicyVersion> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<PolicyVersion> findAllByInstitutionIdAndPolicyIdOrderByVersionNumberDesc(UUID institutionId, UUID policyId);
    Optional<PolicyVersion> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
