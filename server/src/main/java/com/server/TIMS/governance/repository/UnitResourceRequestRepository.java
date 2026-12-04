package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.UnitResourceRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UnitResourceRequestRepository extends JpaRepository<UnitResourceRequest, UUID> {
    List<UnitResourceRequest> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<UnitResourceRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
