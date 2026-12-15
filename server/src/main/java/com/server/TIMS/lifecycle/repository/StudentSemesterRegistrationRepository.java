package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentSemesterRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentSemesterRegistrationRepository extends JpaRepository<StudentSemesterRegistration, UUID> {
    List<StudentSemesterRegistration> findAllByInstitutionIdOrderByRegisteredAtDesc(UUID institutionId);
    List<StudentSemesterRegistration> findAllByInstitutionIdAndStudentIdOrderByRegisteredAtDesc(UUID institutionId, UUID studentId);
    Optional<StudentSemesterRegistration> findByInstitutionIdAndStudentIdAndAcademicPeriodId(
        UUID institutionId, UUID studentId, UUID academicPeriodId);
    Optional<StudentSemesterRegistration> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
