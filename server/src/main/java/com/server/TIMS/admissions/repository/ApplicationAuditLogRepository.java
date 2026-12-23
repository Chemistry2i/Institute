package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.ApplicationAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApplicationAuditLogRepository extends JpaRepository<ApplicationAuditLog, UUID> {
    List<ApplicationAuditLog> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
