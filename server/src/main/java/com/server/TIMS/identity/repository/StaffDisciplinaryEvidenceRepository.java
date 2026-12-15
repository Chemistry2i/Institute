package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffDisciplinaryEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StaffDisciplinaryEvidenceRepository extends JpaRepository<StaffDisciplinaryEvidence, UUID> {
    List<StaffDisciplinaryEvidence> findAllByInstitutionIdAndCaseIdOrderByCreatedAtDesc(UUID institutionId, UUID caseId);
}
