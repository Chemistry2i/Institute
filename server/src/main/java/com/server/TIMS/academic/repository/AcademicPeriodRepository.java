package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.Semester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AcademicPeriodRepository extends JpaRepository<AcademicPeriod, UUID> {
    boolean existsByInstitutionIdAndAcademicYearAndSemester(UUID institutionId, String academicYear, Semester semester);
    java.util.Optional<AcademicPeriod> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AcademicPeriod> findAllByInstitutionId(UUID institutionId);
    List<AcademicPeriod> findAllByInstitutionIdAndIdIn(UUID institutionId, Collection<UUID> ids);
    List<AcademicPeriod> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
}
