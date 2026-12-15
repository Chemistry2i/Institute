package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffDisciplinaryDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffDisciplinaryDecisionRepository extends JpaRepository<StaffDisciplinaryDecision, UUID> {
    List<StaffDisciplinaryDecision> findAllByInstitutionIdAndCaseIdOrderByCreatedAtDesc(UUID institutionId, UUID caseId);
    Optional<StaffDisciplinaryDecision> findFirstByInstitutionIdAndCaseIdOrderByCreatedAtDesc(UUID institutionId, UUID caseId);
}
