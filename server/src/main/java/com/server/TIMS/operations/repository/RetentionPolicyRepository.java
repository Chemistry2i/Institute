package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.RetentionPolicy;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RetentionPolicyRepository extends JpaRepository<RetentionPolicy, UUID> {
    List<RetentionPolicy> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<RetentionPolicy> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndResourceType(UUID institutionId, String resourceType);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select policy from RetentionPolicy policy where policy.id = :id and policy.institutionId = :institutionId")
    Optional<RetentionPolicy> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
