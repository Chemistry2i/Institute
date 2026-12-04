package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationRestriction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationRestrictionRepository extends JpaRepository<ExaminationRestriction, UUID> {
    List<ExaminationRestriction> findAllByInstitutionIdAndStudentIdOrderByImposedAtDesc(
            UUID institutionId, UUID studentId);
    List<ExaminationRestriction> findAllByInstitutionIdAndExaminationSessionId(UUID institutionId, UUID examinationSessionId);
    List<ExaminationRestriction> findAllByInstitutionIdAndCourseUnitId(UUID institutionId, UUID courseUnitId);
    List<ExaminationRestriction> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
    List<ExaminationRestriction> findAllByInstitutionIdAndRestrictionType(UUID institutionId, String restrictionType);
    Optional<ExaminationRestriction> findByInstitutionIdAndStudentIdAndExaminationSessionIdAndCourseUnitId(
            UUID institutionId, UUID studentId, UUID examinationSessionId, UUID courseUnitId);
}