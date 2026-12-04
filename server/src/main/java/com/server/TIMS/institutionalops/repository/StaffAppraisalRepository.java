package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.StaffAppraisal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffAppraisalRepository extends JpaRepository<StaffAppraisal, UUID> {
    List<StaffAppraisal> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StaffAppraisal> findByInstitutionIdAndStaffNumberOrderByCreatedAtDesc(UUID institutionId, String staffNumber);
    Optional<StaffAppraisal> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
