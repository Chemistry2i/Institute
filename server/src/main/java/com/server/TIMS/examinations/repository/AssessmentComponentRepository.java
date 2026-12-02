package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.AssessmentComponent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent,UUID>{
 List<AssessmentComponent> findAllByInstitutionIdAndOfferingId(UUID institutionId,UUID offeringId);
 Optional<AssessmentComponent> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select component from AssessmentComponent component where component.id = :id and component.institutionId = :institutionId")
 Optional<AssessmentComponent> findByIdAndInstitutionIdForUpdate(
  @Param("id") UUID id,@Param("institutionId") UUID institutionId);
 boolean existsByInstitutionIdAndOfferingIdAndCodeIgnoreCase(UUID institutionId,UUID offeringId,String code);
}
