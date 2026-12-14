package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.InvigilationAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvigilationAssignmentRepository extends JpaRepository<InvigilationAssignment, UUID> {
    Optional<InvigilationAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<InvigilationAssignment> findAllByInstitutionIdAndExaminationScheduleId(UUID institutionId, UUID examinationScheduleId);
    List<InvigilationAssignment> findAllByInstitutionIdAndExaminationSessionId(UUID institutionId, UUID examinationSessionId);
    List<InvigilationAssignment> findAllByInstitutionIdAndStaffAccountId(UUID institutionId, UUID staffAccountId);
}
