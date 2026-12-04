package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.StudentProgrammeEnrolment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProgrammeEnrolmentRepository extends JpaRepository<StudentProgrammeEnrolment, UUID> {
    Optional<StudentProgrammeEnrolment> findByInstitutionIdAndStudentIdAndEnrolmentStatus(
            UUID institutionId, UUID studentId, String enrolmentStatus);
    List<StudentProgrammeEnrolment> findAllByInstitutionIdAndStudentIdOrderByYearOfStudyDesc(
            UUID institutionId, UUID studentId);
    List<StudentProgrammeEnrolment> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<StudentProgrammeEnrolment> findAllByInstitutionIdAndEnrolmentStatus(UUID institutionId, String enrolmentStatus);
    Optional<StudentProgrammeEnrolment> findByInstitutionIdAndStudentIdAndProgrammeId(
            UUID institutionId, UUID studentId, UUID programmeId);
}