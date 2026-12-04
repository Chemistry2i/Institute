package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.CourseRegistrationSlip;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseRegistrationSlipRepository extends JpaRepository<CourseRegistrationSlip, UUID> {
    List<CourseRegistrationSlip> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<CourseRegistrationSlip> findAllByInstitutionIdAndCourseRegistrationId(UUID institutionId, UUID courseRegistrationId);
    List<CourseRegistrationSlip> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<CourseRegistrationSlip> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<CourseRegistrationSlip> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<CourseRegistrationSlip> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}