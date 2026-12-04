package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentProfileChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProfileChangeRequestRepository extends JpaRepository<StudentProfileChangeRequest, UUID> {
    List<StudentProfileChangeRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentProfileChangeRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentProfileChangeRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
