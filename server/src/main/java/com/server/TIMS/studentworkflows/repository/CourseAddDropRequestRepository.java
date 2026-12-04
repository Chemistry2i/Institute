package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.CourseAddDropRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseAddDropRequestRepository extends JpaRepository<CourseAddDropRequest, UUID> {
    List<CourseAddDropRequest> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<CourseAddDropRequest> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<CourseAddDropRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
