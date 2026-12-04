package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ProgrammeChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammeChangeRequestRepository extends JpaRepository<ProgrammeChangeRequest, UUID> {
    List<ProgrammeChangeRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ProgrammeChangeRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<ProgrammeChangeRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
