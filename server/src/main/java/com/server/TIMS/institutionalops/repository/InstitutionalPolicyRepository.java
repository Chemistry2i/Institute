package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.InstitutionalPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionalPolicyRepository extends JpaRepository<InstitutionalPolicy, UUID> {
    List<InstitutionalPolicy> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<InstitutionalPolicy> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
