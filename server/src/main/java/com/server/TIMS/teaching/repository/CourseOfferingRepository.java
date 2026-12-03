package com.server.TIMS.teaching.repository;
import com.server.TIMS.teaching.domain.CourseOffering; import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface CourseOfferingRepository extends JpaRepository<CourseOffering,UUID>{
    List<CourseOffering> findAllByInstitutionId(UUID institutionId);
    Optional<CourseOffering> findByIdAndInstitutionId(UUID id,UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select offering from CourseOffering offering where offering.id = :id and offering.institutionId = :institutionId")
    Optional<CourseOffering> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id,@Param("institutionId") UUID institutionId);
    List<CourseOffering> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId,UUID periodId);
    List<CourseOffering> findAllByInstitutionIdAndActiveTrue(UUID institutionId);
    List<CourseOffering> findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(UUID institutionId,UUID staffId);
    List<CourseOffering> findAllByInstitutionIdAndAssignedStaffId(UUID institutionId, UUID staffId);
    List<CourseOffering> findAllByInstitutionIdAndIdIn(UUID institutionId, List<UUID> ids);
    boolean existsByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndCohort(UUID institutionId,UUID courseId,UUID periodId,String cohort);
}
