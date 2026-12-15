package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffDisciplinaryCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffDisciplinaryCaseRepository extends JpaRepository<StaffDisciplinaryCase, UUID> {
    Optional<StaffDisciplinaryCase> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StaffDisciplinaryCase> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    boolean existsByInstitutionIdAndCaseReference(UUID institutionId, String caseReference);
}
