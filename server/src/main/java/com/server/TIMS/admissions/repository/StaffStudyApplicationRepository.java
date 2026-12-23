package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.StaffStudyApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface StaffStudyApplicationRepository extends JpaRepository<StaffStudyApplication, UUID> {
    List<StaffStudyApplication> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
