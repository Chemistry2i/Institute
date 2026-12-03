package com.server.TIMS.notifications.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationDeliveryTest {
    @Test
    void retryClearsCurrentDeliveryTimestampsBeforeRequeueing() {
        NotificationDelivery delivery = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.SMS,
            "+256700000000");
        delivery.markSent("provider-message");
        delivery.markDelivered();

        delivery.retry();

        assertThat(delivery.getStatus()).isEqualTo(NotificationChannelStatus.QUEUE);
        assertThat(delivery.getSentAt()).isNull();
        assertThat(delivery.getDeliveredAt()).isNull();
        assertThat(delivery.getProviderMessageId()).isEqualTo("provider-message");
    }

    @Test
    void retryableFailureUsesIncreasingBackoff() {
        NotificationDelivery delivery = new NotificationDelivery(UUID.randomUUID(), NotificationChannel.EMAIL,
            "staff@example.test");
        Instant before = Instant.now();
        delivery.beginAttempt();

        delivery.markFailed("Temporary SMTP failure", true);

        assertThat(delivery.getStatus()).isEqualTo(NotificationChannelStatus.QUEUE);
        assertThat(delivery.getNextAttemptAt()).isAfterOrEqualTo(before.plusSeconds(120));
    }
}
