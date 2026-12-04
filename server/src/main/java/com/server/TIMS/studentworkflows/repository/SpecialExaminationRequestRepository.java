package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.SpecialExaminationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpecialExaminationRequestRepository extends JpaRepository<SpecialExaminationRequest, UUID> {
    List<SpecialExaminationRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<SpecialExaminationRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<SpecialExaminationRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
