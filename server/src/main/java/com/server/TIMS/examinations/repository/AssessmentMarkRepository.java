package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.AssessmentMark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AssessmentMarkRepository extends JpaRepository<AssessmentMark,UUID>{
 Optional<AssessmentMark> findByInstitutionIdAndComponentIdAndStudentId(UUID institutionId,UUID componentId,UUID studentId);
 List<AssessmentMark> findAllByInstitutionIdAndComponentId(UUID institutionId,UUID componentId);
 Optional<AssessmentMark> findByIdAndInstitutionId(UUID id,UUID institutionId);
}
