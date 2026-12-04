package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationPermitCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationPermitCourseRepository extends JpaRepository<ExaminationPermitCourse, UUID> {
    List<ExaminationPermitCourse> findAllByInstitutionIdAndExaminationPermitId(
            UUID institutionId, UUID examinationPermitId);
    List<ExaminationPermitCourse> findAllByInstitutionIdAndCourseUnitId(UUID institutionId, UUID courseUnitId);
    Optional<ExaminationPermitCourse> findByInstitutionIdAndExaminationPermitIdAndCourseUnitId(
            UUID institutionId, UUID examinationPermitId, UUID courseUnitId);
}