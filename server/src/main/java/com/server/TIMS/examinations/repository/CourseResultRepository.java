package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.CourseResult;
import com.server.TIMS.examinations.domain.ResultStatus;
import com.server.TIMS.academic.domain.Semester;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface CourseResultRepository extends JpaRepository<CourseResult,UUID>{
 interface StatusCount { ResultStatus getStatus(); long getCount(); }
 interface MonthlyPublishedOutcome {
  Integer getTrendYear(); Integer getTrendMonth(); Long getPublishedResults(); Long getPassedResults();
 }
 interface PublishedGpaInput {
  java.util.UUID getStudentId();
  java.util.UUID getAcademicPeriodId();
  java.util.UUID getCourseUnitId();
  BigDecimal getGradePoints();
  LocalDateTime getPublishedAt();
  Integer getCreditUnits();
  String getAcademicYear();
  Semester getSemester();
  LocalDate getPeriodStartsOn();
 }
 @Query("""
  select result.studentId as studentId, offering.academicPeriodId as academicPeriodId,
         offering.courseUnitId as courseUnitId, result.gradePoints as gradePoints,
         result.publishedAt as publishedAt, course.creditUnits as creditUnits,
         period.academicYear as academicYear, period.semester as semester,
         period.startsOn as periodStartsOn
  from CourseResult result, CourseOffering offering, CourseUnit course, AcademicPeriod period
  where result.institutionId = :institutionId and offering.institutionId = :institutionId
    and course.institutionId = :institutionId and period.institutionId = :institutionId
    and result.offeringId = offering.id and offering.courseUnitId = course.id
    and offering.academicPeriodId = period.id
    and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
    and offering.academicPeriodId in :academicPeriodIds
  order by period.startsOn, result.studentId, result.publishedAt desc
  """)
 java.util.List<PublishedGpaInput> publishedGpaInputs(@Param("institutionId") java.util.UUID institutionId,
  @Param("academicPeriodIds") java.util.Collection<java.util.UUID> academicPeriodIds);
 @Query("""
  select function('year', result.publishedAt) as trendYear,
         function('month', result.publishedAt) as trendMonth,
         count(result.id) as publishedResults,
         sum(case when result.passStatus = true then 1 else 0 end) as passedResults
  from CourseResult result, CourseOffering offering
  where result.institutionId = :institutionId and offering.institutionId = :institutionId
    and result.offeringId = offering.id
    and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
    and result.publishedAt >= :from and result.publishedAt < :to
  group by function('year', result.publishedAt), function('month', result.publishedAt)
  """)
 List<MonthlyPublishedOutcome> monthlyPublishedOutcomes(@Param("institutionId") UUID institutionId,
  @Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);
 @Query("select result.status as status, count(result) as count from CourseResult result where result.institutionId = :institutionId group by result.status")
 List<StatusCount> dashboardCounts(@Param("institutionId") UUID institutionId);
 long countByInstitutionIdAndStatusAndPassStatus(UUID institutionId, ResultStatus status, boolean passStatus);
 @Query("""
  select count(distinct result.studentId) from CourseResult result
  where result.institutionId = :institutionId
    and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
    and not exists (
      select failed.id from CourseResult failed
      where failed.institutionId = :institutionId and failed.studentId = result.studentId
        and failed.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
        and failed.passStatus = false
    )
  """)
 long countProgressionEligibleStudents(@Param("institutionId") UUID institutionId);
 @Query("select count(distinct result.studentId) from CourseResult result where result.institutionId = :institutionId and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED")
 long countStudentsWithPublishedResults(@Param("institutionId") UUID institutionId);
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
