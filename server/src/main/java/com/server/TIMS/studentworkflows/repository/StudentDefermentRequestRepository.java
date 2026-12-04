package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentDefermentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentDefermentRequestRepository extends JpaRepository<StudentDefermentRequest, UUID> {
    List<StudentDefermentRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentDefermentRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentDefermentRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
