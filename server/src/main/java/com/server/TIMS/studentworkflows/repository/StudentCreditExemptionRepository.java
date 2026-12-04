package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.StudentCreditExemption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudentCreditExemptionRepository extends JpaRepository<StudentCreditExemption, UUID> {
    boolean existsByInstitutionIdAndStudentIdAndCourseUnitId(UUID institutionId, UUID studentId, UUID courseUnitId);
    List<StudentCreditExemption> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
}
