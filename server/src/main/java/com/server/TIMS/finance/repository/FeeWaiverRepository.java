package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.FeeWaiver;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeWaiverRepository extends JpaRepository<FeeWaiver, UUID> {
    List<FeeWaiver> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<FeeWaiver> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<FeeWaiver> findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(
            UUID institutionId, UUID studentId, UUID academicPeriodId);
    List<FeeWaiver> findAllByInstitutionIdAndFeeCategoryCodeAndStatus(
            UUID institutionId, String feeCategoryCode, String status);
    List<FeeWaiver> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
}