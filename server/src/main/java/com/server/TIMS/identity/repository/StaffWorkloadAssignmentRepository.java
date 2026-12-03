package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffWorkloadAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffWorkloadAssignmentRepository extends JpaRepository<StaffWorkloadAssignment, UUID> {
    List<StaffWorkloadAssignment> findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(
        UUID institutionId, UUID accountId);
    Optional<StaffWorkloadAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
