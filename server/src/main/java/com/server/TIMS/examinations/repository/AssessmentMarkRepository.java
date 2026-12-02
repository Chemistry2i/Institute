package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.AssessmentMark;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface AssessmentMarkRepository extends JpaRepository<AssessmentMark,UUID>{
 Optional<AssessmentMark> findByInstitutionIdAndComponentIdAndStudentId(UUID institutionId,UUID componentId,UUID studentId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("""
  select mark from AssessmentMark mark
  where mark.institutionId = :institutionId
    and mark.componentId = :componentId
    and mark.studentId = :studentId
  """)
 Optional<AssessmentMark> findByInstitutionIdAndComponentIdAndStudentIdForUpdate(
  @Param("institutionId") UUID institutionId,@Param("componentId") UUID componentId,
  @Param("studentId") UUID studentId);
 List<AssessmentMark> findAllByInstitutionIdAndComponentId(UUID institutionId,UUID componentId);
 Optional<AssessmentMark> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select mark from AssessmentMark mark where mark.id = :id and mark.institutionId = :institutionId")
 Optional<AssessmentMark> findByIdAndInstitutionIdForUpdate(
  @Param("id") UUID id,@Param("institutionId") UUID institutionId);
}
