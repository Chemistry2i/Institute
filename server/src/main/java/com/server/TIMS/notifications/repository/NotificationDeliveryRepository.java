package com.server.TIMS.notifications.repository;

import com.server.TIMS.notifications.domain.NotificationDelivery;
import com.server.TIMS.notifications.domain.NotificationChannelStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {
    List<NotificationDelivery> findAllByInstitutionIdAndNotificationIdOrderByChannelAsc(
        UUID institutionId, UUID notificationId);
    List<NotificationDelivery> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<NotificationDelivery> findAllByInstitutionIdAndStatusOrderByCreatedAtDesc(
        UUID institutionId, NotificationChannelStatus status);
    Optional<NotificationDelivery> findByInstitutionIdAndProviderMessageId(
        UUID institutionId, String providerMessageId);
    Optional<NotificationDelivery> findFirstByProviderMessageId(String providerMessageId);
    Optional<NotificationDelivery> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select delivery from NotificationDelivery delivery where delivery.id = :id and delivery.institutionId = :institutionId")
    Optional<NotificationDelivery> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    List<NotificationDelivery> findAllByInstitutionIdAndNotificationId(UUID institutionId, UUID notificationId);
    List<NotificationDelivery> findAllByInstitutionIdAndNotificationIdIn(
        UUID institutionId, List<UUID> notificationIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select delivery from NotificationDelivery delivery
        where delivery.status = :status
          and delivery.nextAttemptAt <= :now
        order by delivery.nextAttemptAt asc
        """)
    List<NotificationDelivery> lockDueDeliveries(
        @Param("status") NotificationChannelStatus status, @Param("now") Instant now,
        org.springframework.data.domain.Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select delivery from NotificationDelivery delivery
        where delivery.status = :status
          and delivery.nextAttemptAt <= :now
        order by delivery.nextAttemptAt asc
        """)
    List<NotificationDelivery> lockExpiredAttempts(
        @Param("status") NotificationChannelStatus status, @Param("now") Instant now,
        org.springframework.data.domain.Pageable pageable);
}
