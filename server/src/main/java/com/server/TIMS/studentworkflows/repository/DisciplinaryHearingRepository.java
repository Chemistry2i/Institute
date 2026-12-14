package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.DisciplinaryHearing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisciplinaryHearingRepository extends JpaRepository<DisciplinaryHearing, UUID> {
    List<DisciplinaryHearing> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<DisciplinaryHearing> findByInstitutionIdAndDisciplinaryCaseIdOrderByScheduledAtDesc(UUID institutionId, UUID disciplinaryCaseId);
    Optional<DisciplinaryHearing> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
