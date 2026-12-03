package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.NotificationCategory;
import com.server.TIMS.notifications.domain.NotificationCategoryPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationCategoryPreferenceRepository extends JpaRepository<NotificationCategoryPreference, UUID> {
    Optional<NotificationCategoryPreference> findByInstitutionIdAndRecipientUserIdAndCategory(
        UUID institutionId, UUID recipientUserId, NotificationCategory category);
    List<NotificationCategoryPreference> findAllByInstitutionIdAndRecipientUserIdOrderByCategoryAsc(
        UUID institutionId, UUID recipientUserId);
}
