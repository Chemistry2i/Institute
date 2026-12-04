package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.FinancialClearanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FinancialClearanceRecordRepository extends JpaRepository<FinancialClearanceRecord, UUID> {
    List<FinancialClearanceRecord> findAllByInstitutionIdOrderByEvaluatedAtDesc(UUID institutionId);
    List<FinancialClearanceRecord> findAllByInstitutionIdAndStudentIdOrderByEvaluatedAtDesc(UUID institutionId, UUID studentId);
}
