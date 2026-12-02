package com.server.TIMS.teaching.repository;
import com.server.TIMS.teaching.domain.CourseOffering; import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CourseOfferingRepository extends JpaRepository<CourseOffering,UUID>{
    Optional<CourseOffering> findByIdAndInstitutionId(UUID id,UUID institutionId);
    List<CourseOffering> findAllByInstitutionIdAndAcademicPeriodId(UUID institutionId,UUID periodId);
    List<CourseOffering> findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(UUID institutionId,UUID staffId);
    boolean existsByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndCohort(UUID institutionId,UUID courseId,UUID periodId,String cohort);
}
