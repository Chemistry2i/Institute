package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.CourseCoverageRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseCoverageRecordRepository extends JpaRepository<CourseCoverageRecord, UUID> {
    List<CourseCoverageRecord> findAllByInstitutionIdOrderByPlannedDateAsc(UUID institutionId);
    Optional<CourseCoverageRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
