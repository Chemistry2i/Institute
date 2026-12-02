package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {
    Optional<NotificationPreference> findByInstitutionIdAndRecipientUserId(
        UUID institutionId, UUID recipientUserId);
}
