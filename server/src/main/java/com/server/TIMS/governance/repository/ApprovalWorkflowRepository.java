package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ApprovalWorkflow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalWorkflowRepository extends JpaRepository<ApprovalWorkflow, UUID> {
    List<ApprovalWorkflow> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    Optional<ApprovalWorkflow> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ApprovalWorkflow> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<ApprovalWorkflow> findFirstByInstitutionIdAndModuleKeyIgnoreCaseAndAcademicUnitId(
        UUID institutionId, String moduleKey, UUID academicUnitId);
    boolean existsByInstitutionIdAndModuleKeyIgnoreCaseAndAcademicUnitId(
        UUID institutionId, String moduleKey, UUID academicUnitId);
}
