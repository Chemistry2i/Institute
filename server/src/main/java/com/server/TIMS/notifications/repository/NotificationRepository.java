package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.Notification;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    long countByInstitutionIdAndStatus(UUID institutionId, NotificationDeliveryStatus status);
    Optional<Notification> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
