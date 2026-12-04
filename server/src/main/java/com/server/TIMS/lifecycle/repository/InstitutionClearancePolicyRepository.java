package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.InstitutionClearancePolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionClearancePolicyRepository extends JpaRepository<InstitutionClearancePolicy, UUID> {
    List<InstitutionClearancePolicy> findAllByInstitutionIdOrderByActivityTypeAsc(UUID institutionId);
    Optional<InstitutionClearancePolicy> findByInstitutionIdAndActivityTypeIgnoreCase(UUID institutionId, String activityType);
}
