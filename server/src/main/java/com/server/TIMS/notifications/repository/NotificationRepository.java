package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.Notification;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<Notification> findTop200ByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<Notification> findAllByInstitutionIdAndCampaignIdOrderByCreatedAtAsc(UUID institutionId, UUID campaignId);
    @Query("""
        select notification from Notification notification
        where notification.institutionId = :institutionId
          and notification.recipientUserId = :recipientUserId
          and (notification.scheduledAt is null or notification.scheduledAt <= :now)
        order by notification.createdAt desc
        """)
    Page<Notification> findInboxForRecipient(@Param("institutionId") UUID institutionId,
        @Param("recipientUserId") UUID recipientUserId, @Param("now") Instant now, Pageable pageable);
    long countByInstitutionIdAndStatus(UUID institutionId, NotificationDeliveryStatus status);
    @Query("""
        select count(notification) from Notification notification
        where notification.institutionId = :institutionId
          and notification.recipientUserId = :recipientUserId
          and notification.readAt is null
          and (notification.scheduledAt is null or notification.scheduledAt <= :now)
        """)
    long countUnreadForRecipient(@Param("institutionId") UUID institutionId,
        @Param("recipientUserId") UUID recipientUserId, @Param("now") Instant now);
    Optional<Notification> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<Notification> findByIdAndInstitutionIdAndRecipientUserId(UUID id, UUID institutionId, UUID recipientUserId);
}
