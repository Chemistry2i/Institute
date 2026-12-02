package com.server.TIMS.examinations.repository;
import com.server.TIMS.examinations.domain.AssessmentComponent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent,UUID>{
 List<AssessmentComponent> findAllByInstitutionIdAndOfferingId(UUID institutionId,UUID offeringId);
 Optional<AssessmentComponent> findByIdAndInstitutionId(UUID id,UUID institutionId);
 boolean existsByInstitutionIdAndOfferingIdAndCodeIgnoreCase(UUID institutionId,UUID offeringId,String code);
}
