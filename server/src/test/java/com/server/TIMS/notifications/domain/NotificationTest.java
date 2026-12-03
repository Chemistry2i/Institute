package com.server.TIMS.notifications.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTest {
    @Test
    void failedNotificationCanBeRetried() {
        Notification notification = new Notification(null, "staff@example.test", "Notice", "Message");

        notification.markFailed("Temporary delivery failure");
        notification.retry();

        assertThat(notification.getStatus()).isEqualTo(NotificationDeliveryStatus.QUEUE);
        assertThat(notification.getLastError()).isNull();
        assertThat(notification.getAttemptCount()).isEqualTo(1);
    }

    @Test
    void successfulNotificationRecordsSentState() {
        Notification notification = new Notification(null, "staff@example.test", "Notice", "Message");

        notification.markSent();

        assertThat(notification.getStatus()).isEqualTo(NotificationDeliveryStatus.SENT);
        assertThat(notification.getSentAt()).isNotNull();
        assertThat(notification.getAttemptCount()).isEqualTo(1);
    }

    @Test
    void aggregateRemainsQueuedUntilEveryChannelCompletes() {
        Notification notification = new Notification(null, "staff@example.test", null, "Notice", "Message",
            NotificationCategory.GENERAL, null, null, null);
        NotificationDelivery email = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.EMAIL,
            "staff@example.test");
        NotificationDelivery sms = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.SMS,
            "+256700000000");
        email.markSent(null);

        notification.updateDeliveryState(List.of(email, sms));

        assertThat(notification.getStatus()).isEqualTo(NotificationDeliveryStatus.QUEUE);
        assertThat(notification.getSentAt()).isNull();
    }

    @Test
    void aggregateReportsFailureWhenOneChannelFailsAfterAnotherSucceeds() {
        Notification notification = new Notification(null, "staff@example.test", null, "Notice", "Message",
            NotificationCategory.GENERAL, null, null, null);
        NotificationDelivery email = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.EMAIL,
            "staff@example.test");
        NotificationDelivery sms = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.SMS,
            "+256700000000");
        email.markFailed("Mailbox unavailable", false);
        sms.markSent("provider-message");

        notification.updateDeliveryState(List.of(email, sms));

        assertThat(notification.getStatus()).isEqualTo(NotificationDeliveryStatus.FAILED);
        assertThat(notification.getLastError()).isEqualTo("Mailbox unavailable");
    }

}
