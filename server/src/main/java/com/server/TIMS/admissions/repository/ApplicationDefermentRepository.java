package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.ApplicationDeferment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApplicationDefermentRepository extends JpaRepository<ApplicationDeferment, UUID> {
    List<ApplicationDeferment> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
