package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.DisciplinaryEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisciplinaryEvidenceRepository extends JpaRepository<DisciplinaryEvidence, UUID> {
    List<DisciplinaryEvidence> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<DisciplinaryEvidence> findByInstitutionIdAndDisciplinaryCaseIdOrderByCreatedAtDesc(UUID institutionId, UUID disciplinaryCaseId);
    Optional<DisciplinaryEvidence> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
