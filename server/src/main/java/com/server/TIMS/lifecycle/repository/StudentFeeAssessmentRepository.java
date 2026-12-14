package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentFeeAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentFeeAssessmentRepository extends JpaRepository<StudentFeeAssessment, UUID> {
    Optional<StudentFeeAssessment> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StudentFeeAssessment> findAllByInstitutionIdOrderByAssessedAtDesc(UUID institutionId);
    List<StudentFeeAssessment> findAllByInstitutionIdAndStudentIdOrderByAssessedAtDesc(UUID institutionId, UUID studentId);
}
