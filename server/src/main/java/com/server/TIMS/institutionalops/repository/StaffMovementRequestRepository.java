package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.StaffMovementRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffMovementRequestRepository extends JpaRepository<StaffMovementRequest, UUID> {
    List<StaffMovementRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<StaffMovementRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
