package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.ResultsRemarkRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResultsRemarkRequestRepository extends JpaRepository<ResultsRemarkRequest, UUID> {
    List<ResultsRemarkRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResultsRemarkRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<ResultsRemarkRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
