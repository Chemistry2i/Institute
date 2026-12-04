package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRegistrationRepository extends JpaRepository<StudentRegistration, UUID> {
    Optional<StudentRegistration> findByInstitutionIdAndStudentIdAndAcademicPeriodId(
            UUID institutionId, UUID studentId, UUID academicPeriodId);
    List<StudentRegistration> findAllByInstitutionIdAndStudentIdOrderByRegisteredAtDesc(
            UUID institutionId, UUID studentId);
    List<StudentRegistration> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<StudentRegistration> findAllByInstitutionIdAndRegistrationStatus(UUID institutionId, String registrationStatus);
    List<StudentRegistration> findAllByInstitutionIdAndProgrammeEnrolmentId(UUID institutionId, UUID programmeEnrolmentId);
}