package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.FeeDiscount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeeDiscountRepository extends JpaRepository<FeeDiscount, UUID> {
    List<FeeDiscount> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<FeeDiscount> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId, UUID academicPeriodId);
    List<FeeDiscount> findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(
            UUID institutionId, UUID studentId, UUID academicPeriodId);
    List<FeeDiscount> findAllByInstitutionIdAndFeeCategoryCodeAndStatus(
            UUID institutionId, String feeCategoryCode, String status);
    List<FeeDiscount> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
}