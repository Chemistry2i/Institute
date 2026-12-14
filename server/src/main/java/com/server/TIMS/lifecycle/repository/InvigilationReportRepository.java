package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.InvigilationReport;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvigilationReportRepository extends JpaRepository<InvigilationReport, UUID> {
    List<InvigilationReport> findAllByInstitutionIdAndAssignmentId(UUID institutionId, UUID assignmentId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from InvigilationReport r where r.id = :id and r.institutionId = :institutionId")
    Optional<InvigilationReport> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
