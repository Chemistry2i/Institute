package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.ExternalExaminerMarksheetSignoff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExternalExaminerMarksheetSignoffRepository
        extends JpaRepository<ExternalExaminerMarksheetSignoff, UUID> {
    List<ExternalExaminerMarksheetSignoff> findAllByInstitutionIdAndGrantIdOrderBySignedAtAsc(
        UUID institutionId, UUID grantId);

    Optional<ExternalExaminerMarksheetSignoff> findByInstitutionIdAndGrantIdAndCourseUnitId(
        UUID institutionId, UUID grantId, UUID courseUnitId);
}
