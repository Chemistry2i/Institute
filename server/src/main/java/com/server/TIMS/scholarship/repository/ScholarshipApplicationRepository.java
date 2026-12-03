package com.server.TIMS.scholarship.repository;

import com.server.TIMS.scholarship.domain.ScholarshipApplication;
import com.server.TIMS.scholarship.domain.ScholarshipApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScholarshipApplicationRepository extends JpaRepository<ScholarshipApplication, UUID> {
    List<ScholarshipApplication> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ScholarshipApplication> findAllByInstitutionIdAndProgramIdOrderByCreatedAtDesc(UUID institutionId, UUID programId);
    Optional<ScholarshipApplication> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndProgramIdAndStudentIdAndAcademicPeriodId(
        UUID institutionId, UUID programId, UUID studentId, UUID academicPeriodId);
    boolean existsByInstitutionIdAndProgramId(UUID institutionId, UUID programId);
    boolean existsByInstitutionIdAndRenewalOfApplicationId(UUID institutionId, UUID renewalOfApplicationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from ScholarshipApplication application where application.id = :id and application.institutionId = :institutionId")
    Optional<ScholarshipApplication> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    @Query("""
        select coalesce(sum(application.approvedAmount), 0)
        from ScholarshipApplication application
        where application.institutionId = :institutionId
          and application.programId = :programId
          and application.status = :status
        """)
    BigDecimal sumApprovedAmount(@Param("institutionId") UUID institutionId,
                                 @Param("programId") UUID programId,
                                 @Param("status") ScholarshipApplicationStatus status);
}
