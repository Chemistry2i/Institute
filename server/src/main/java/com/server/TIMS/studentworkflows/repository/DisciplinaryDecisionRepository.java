package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.DisciplinaryDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisciplinaryDecisionRepository extends JpaRepository<DisciplinaryDecision, UUID> {
    List<DisciplinaryDecision> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<DisciplinaryDecision> findByInstitutionIdAndDisciplinaryCaseIdOrderByCreatedAtDesc(UUID institutionId, UUID disciplinaryCaseId);
    Optional<DisciplinaryDecision> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
