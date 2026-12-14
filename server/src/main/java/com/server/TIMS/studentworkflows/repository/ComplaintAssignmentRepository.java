package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ComplaintAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComplaintAssignmentRepository extends JpaRepository<ComplaintAssignment, UUID> {
    List<ComplaintAssignment> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ComplaintAssignment> findByInstitutionIdAndComplaintIdOrderByCreatedAtDesc(UUID institutionId, UUID complaintId);
    Optional<ComplaintAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
