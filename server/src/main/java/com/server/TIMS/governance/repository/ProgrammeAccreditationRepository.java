package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ProgrammeAccreditation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammeAccreditationRepository extends JpaRepository<ProgrammeAccreditation, UUID> {
    List<ProgrammeAccreditation> findAllByInstitutionIdOrderByExpiresOnAsc(UUID institutionId);
    Optional<ProgrammeAccreditation> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
