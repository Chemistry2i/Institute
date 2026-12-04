package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.RetentionPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RetentionPolicyRepository extends JpaRepository<RetentionPolicy, UUID> {
    List<RetentionPolicy> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<RetentionPolicy> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndResourceType(UUID institutionId, String resourceType);
}
