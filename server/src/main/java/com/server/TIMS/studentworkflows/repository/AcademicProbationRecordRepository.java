package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.AcademicProbationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicProbationRecordRepository extends JpaRepository<AcademicProbationRecord, UUID> {
    List<AcademicProbationRecord> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<AcademicProbationRecord> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<AcademicProbationRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndStudentIdAndAcademicPeriodId(UUID institutionId, UUID studentId, UUID academicPeriodId);
}
