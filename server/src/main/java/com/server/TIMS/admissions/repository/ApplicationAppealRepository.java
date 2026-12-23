package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.ApplicationAppeal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApplicationAppealRepository extends JpaRepository<ApplicationAppeal, UUID> {
    List<ApplicationAppeal> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
