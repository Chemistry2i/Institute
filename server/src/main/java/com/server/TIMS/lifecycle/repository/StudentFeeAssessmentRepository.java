package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentFeeAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudentFeeAssessmentRepository extends JpaRepository<StudentFeeAssessment, UUID> {
    List<StudentFeeAssessment> findAllByInstitutionIdOrderByAssessedAtDesc(UUID institutionId);
    List<StudentFeeAssessment> findAllByInstitutionIdAndStudentIdOrderByAssessedAtDesc(UUID institutionId, UUID studentId);
}
