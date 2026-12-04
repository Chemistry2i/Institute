package com.server.TIMS.notifications.application;

import com.server.TIMS.notifications.domain.NotificationChannel;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class NotificationAutomation {
    private final NotificationService notifications;
    private final EmailNotificationSender emailSender;
    private final AfricaTalkingSmsSender smsSender;
    private final PushNotificationSender pushSender;

    public NotificationAutomation(NotificationService notifications, EmailNotificationSender emailSender,
                                  AfricaTalkingSmsSender smsSender, PushNotificationSender pushSender) {
        this.notifications = notifications;
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.pushSender = pushSender;
    }

    @Scheduled(fixedDelayString = "${app.notifications.poll-interval-ms:15000}")
    public void dispatchDueDeliveries() {
        notifications.recoverExpiredDeliveries(Instant.now());
        for (var deliveryId : notifications.claimDueDeliveries(Instant.now())) {
            NotificationService.DeliveryWork work = notifications.deliveryWork(deliveryId);
            if (!work.preferencesEnabled()) {
                notifications.failDelivery(deliveryId,
                    "Recipient disabled this channel or notification category after it was scheduled", false);
                continue;
            }
            try {
                if (work.channel() == NotificationChannel.EMAIL) {
                    emailSender.send(work.recipientAddress(), work.subject(), work.body());
                    notifications.finishDelivery(deliveryId, null);
                } else if (work.channel() == NotificationChannel.SMS) {
                    String providerMessageId = smsSender.send(work.recipientAddress(), work.body());
                    notifications.finishDelivery(deliveryId, providerMessageId);
                } else {
                    pushSender.send(work.recipientAddress(), work.subject(), work.body());
                    notifications.finishDelivery(deliveryId, null);
                }
            } catch (NotificationDeliveryException exception) {
                notifications.failDelivery(deliveryId, exception.getMessage(), exception.isRetryable());
            }
        }
    }

    @Scheduled(fixedDelayString = "${app.notifications.schedule-poll-interval-ms:30000}")
    public void materializeSchedules() {
        notifications.processDueSchedules(Instant.now());
    }
}
