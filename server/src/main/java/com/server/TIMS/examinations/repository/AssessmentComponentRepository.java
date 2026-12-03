package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.AssessmentComponent;
import com.server.TIMS.examinations.domain.AssessmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent,UUID>{
 interface StatusCount { AssessmentStatus getStatus(); long getCount(); }
 List<AssessmentComponent> findAllByInstitutionIdAndOfferingId(UUID institutionId,UUID offeringId);
 List<AssessmentComponent> findAllByInstitutionIdAndOfferingIdIn(UUID institutionId,Collection<UUID> offeringIds);
 @Query("select component.status as status, count(component) as count from AssessmentComponent component where component.institutionId = :institutionId group by component.status")
 List<StatusCount> dashboardCounts(@Param("institutionId") UUID institutionId);
 @Query("select component.status as status, count(component) as count from AssessmentComponent component where component.institutionId = :institutionId and component.offeringId in :offeringIds group by component.status")
 List<StatusCount> dashboardCountsByOfferings(@Param("institutionId") UUID institutionId,@Param("offeringIds") Collection<UUID> offeringIds);
 Optional<AssessmentComponent> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select component from AssessmentComponent component where component.id = :id and component.institutionId = :institutionId")
 Optional<AssessmentComponent> findByIdAndInstitutionIdForUpdate(
  @Param("id") UUID id,@Param("institutionId") UUID institutionId);
 boolean existsByInstitutionIdAndOfferingIdAndCodeIgnoreCase(UUID institutionId,UUID offeringId,String code);
}
