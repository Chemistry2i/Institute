package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.FinancialAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FinancialAdjustmentRepository extends JpaRepository<FinancialAdjustment, UUID> {
    List<FinancialAdjustment> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<FinancialAdjustment> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<FinancialAdjustment> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    List<FinancialAdjustment> findAllByInstitutionIdAndReferenceIdAndReferenceType(
            UUID institutionId, UUID referenceId, String referenceType);
    Optional<FinancialAdjustment> findByInstitutionIdAndReferenceIdAndReferenceTypeAndAdjustmentType(
            UUID institutionId, UUID referenceId, String referenceType, String adjustmentType);
}