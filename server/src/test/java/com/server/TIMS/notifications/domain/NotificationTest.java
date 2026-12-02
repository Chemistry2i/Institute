package com.server.TIMS.notifications.domain;

import org.junit.jupiter.api.Test;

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
}
