package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {
    List<NotificationTemplate> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    Optional<NotificationTemplate> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<NotificationTemplate> findByInstitutionIdAndTemplateKeyIgnoreCase(UUID institutionId, String templateKey);
}
