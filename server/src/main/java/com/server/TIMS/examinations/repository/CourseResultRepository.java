package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.CourseResult;
import com.server.TIMS.examinations.domain.ResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CourseResultRepository extends JpaRepository<CourseResult,UUID>{
 Optional<CourseResult> findByIdAndInstitutionId(UUID id,UUID institutionId);
 Optional<CourseResult> findByInstitutionIdAndOfferingIdAndStudentId(UUID institutionId,UUID offeringId,UUID studentId);
 List<CourseResult> findAllByInstitutionIdAndOfferingId(UUID institutionId,UUID offeringId);
 List<CourseResult> findAllByInstitutionIdAndStudentIdAndStatus(UUID institutionId,UUID studentId,ResultStatus status);
}
