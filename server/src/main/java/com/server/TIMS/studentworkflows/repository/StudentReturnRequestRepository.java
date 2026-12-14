package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentReturnRequestRepository extends JpaRepository<StudentReturnRequest, UUID> {
    List<StudentReturnRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentReturnRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentReturnRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
