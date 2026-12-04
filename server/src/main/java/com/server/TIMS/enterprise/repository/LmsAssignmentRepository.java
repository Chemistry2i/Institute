package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.LmsAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LmsAssignmentRepository extends JpaRepository<LmsAssignment, UUID> {
    List<LmsAssignment> findByInstitutionIdOrderByDueAtDesc(UUID institutionId);
    Optional<LmsAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
