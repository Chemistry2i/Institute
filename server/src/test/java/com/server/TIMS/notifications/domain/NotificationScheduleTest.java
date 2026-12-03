package com.server.TIMS.notifications.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationScheduleTest {
    @Test
    void oneTimeScheduleDeactivatesAfterDispatch() {
        Instant start = Instant.parse("2026-01-10T09:00:00Z");
        NotificationSchedule schedule = schedule(start, NotificationScheduleFrequency.ONCE, null);

        schedule.advance(start);

        assertThat(schedule.isActive()).isFalse();
        assertThat(schedule.getLastRunAt()).isEqualTo(start);
    }

    @Test
    void recurringScheduleAdvancesAndStopsAfterEndTime() {
        Instant start = Instant.parse("2026-01-10T09:00:00Z");
        Instant end = start.plusSeconds(86400);
        NotificationSchedule schedule = schedule(start, NotificationScheduleFrequency.DAILY, end);

        schedule.advance(start);

        assertThat(schedule.getNextRunAt()).isEqualTo(end);
        assertThat(schedule.isActive()).isTrue();

        schedule.advance(end);

        assertThat(schedule.isActive()).isFalse();
        assertThat(schedule.getLastRunAt()).isEqualTo(end);
    }

    private NotificationSchedule schedule(Instant start, NotificationScheduleFrequency frequency, Instant endsAt) {
        return new NotificationSchedule(UUID.randomUUID(), UUID.randomUUID(), "student@example.test",
            null, true, false, "{}", start, frequency, endsAt, UUID.randomUUID());
    }
}
