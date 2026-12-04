package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentPaymentPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentPaymentPlanRepository extends JpaRepository<StudentPaymentPlan, UUID> {
    Optional<StudentPaymentPlan> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<StudentPaymentPlan> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<StudentPaymentPlan> findAllByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(
        UUID institutionId, UUID studentId, UUID academicPeriodId, String status);
}
