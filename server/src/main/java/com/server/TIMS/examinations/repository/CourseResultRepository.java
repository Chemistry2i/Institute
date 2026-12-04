package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.CourseResult;
import com.server.TIMS.examinations.domain.ResultStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface CourseResultRepository extends JpaRepository<CourseResult,UUID>{
 interface StatusCount { ResultStatus getStatus(); long getCount(); }
 @Query("select result.status as status, count(result) as count from CourseResult result where result.institutionId = :institutionId group by result.status")
 List<StatusCount> dashboardCounts(@Param("institutionId") UUID institutionId);
 @Query("select result.status as status, count(result) as count from CourseResult result where result.institutionId = :institutionId and result.offeringId in :offeringIds group by result.status")
 List<StatusCount> dashboardCountsByOfferings(@Param("institutionId") UUID institutionId,@Param("offeringIds") Collection<UUID> offeringIds);
 @Query("""
  select count(result) from CourseResult result, CourseOffering offering
  where result.institutionId = :institutionId and offering.institutionId = :institutionId
    and result.offeringId = offering.id and result.status = :status
    and (:academicPeriodId is null or offering.academicPeriodId = :academicPeriodId)
  """)
 long countByAcademicPeriodAndStatus(@Param("institutionId") UUID institutionId,
                                     @Param("academicPeriodId") UUID academicPeriodId,
                                     @Param("status") ResultStatus status);
 Optional<CourseResult> findByIdAndInstitutionId(UUID id,UUID institutionId);
 Optional<CourseResult> findByInstitutionIdAndOfferingIdAndStudentId(UUID institutionId,UUID offeringId,UUID studentId);
 List<CourseResult> findAllByInstitutionIdAndOfferingId(UUID institutionId,UUID offeringId);
 List<CourseResult> findAllByInstitutionIdAndStudentIdAndStatus(UUID institutionId,UUID studentId,ResultStatus status);
}
