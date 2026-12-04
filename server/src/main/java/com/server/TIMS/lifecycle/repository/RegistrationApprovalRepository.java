package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.RegistrationApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationApprovalRepository extends JpaRepository<RegistrationApproval, UUID> {
    List<RegistrationApproval> findAllByInstitutionIdAndStudentRegistrationIdOrderByApprovalStepAsc(
            UUID institutionId, UUID studentRegistrationId);
    List<RegistrationApproval> findAllByInstitutionIdAndApproverRoleAndStatus(
            UUID institutionId, String approverRole, String status);
    List<RegistrationApproval> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<RegistrationApproval> findByInstitutionIdAndStudentRegistrationIdAndApprovalStep(
            UUID institutionId, UUID studentRegistrationId, String approvalStep);
}