package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ComplaintResolution;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComplaintResolutionRepository extends JpaRepository<ComplaintResolution, UUID> {
    List<ComplaintResolution> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ComplaintResolution> findByInstitutionIdAndComplaintIdOrderByCreatedAtDesc(UUID institutionId, UUID complaintId);
    Optional<ComplaintResolution> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
