package com.server.TIMS.registration.repository;

import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface CourseRegistrationRepository extends JpaRepository<CourseRegistration, UUID> {
    boolean existsByInstitutionIdAndStudentIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(UUID institutionId, UUID studentId, UUID courseUnitId, UUID academicPeriodId, RegistrationStatus status);
    List<CourseRegistration> findByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(UUID institutionId, UUID studentId, UUID academicPeriodId, RegistrationStatus status);
    List<CourseRegistration> findAllByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(
        UUID institutionId, UUID courseUnitId, UUID academicPeriodId, RegistrationStatus status);
    List<CourseRegistration> findAllByInstitutionIdAndOfferingIdAndStatus(
        UUID institutionId, UUID offeringId, RegistrationStatus status);
    boolean existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
        UUID institutionId, UUID studentId, UUID offeringId, RegistrationStatus status);
    long countByInstitutionIdAndOfferingIdAndStatus(
        UUID institutionId, UUID offeringId, RegistrationStatus status);
    long countByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndOfferingIdIsNullAndStatus(
        UUID institutionId, UUID courseUnitId, UUID academicPeriodId, RegistrationStatus status);
    Optional<CourseRegistration> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<CourseRegistration> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    long countByInstitutionIdAndAcademicPeriodIdInAndStatus(
        UUID institutionId, Collection<UUID> academicPeriodIds, RegistrationStatus status);
    List<CourseRegistration> findByInstitutionIdAndStudentIdAndStatus(UUID institutionId, UUID studentId, RegistrationStatus status);
    List<CourseRegistration> findByInstitutionIdAndStudentIdAndAcademicPeriodId(UUID institutionId, UUID studentId, UUID academicPeriodId);
    long countByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(UUID institutionId, UUID courseUnitId, UUID academicPeriodId, RegistrationStatus status);
}
