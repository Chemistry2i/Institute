package com.server.TIMS.graduation.repository;

import com.server.TIMS.graduation.domain.GraduationDepartmentClearance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraduationDepartmentClearanceRepository extends JpaRepository<GraduationDepartmentClearance, UUID> {
    List<GraduationDepartmentClearance> findAllByInstitutionIdAndCandidateId(UUID institutionId, UUID candidateId);
    Optional<GraduationDepartmentClearance> findByInstitutionIdAndCandidateIdAndDepartmentCode(
        UUID institutionId, UUID candidateId, String departmentCode);
}
