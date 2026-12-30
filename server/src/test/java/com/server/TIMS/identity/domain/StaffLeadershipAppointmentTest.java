package com.server.TIMS.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StaffLeadershipAppointmentTest {
    @Test
    void appointmentIsActiveOnlyWithinItsEffectiveDates() {
        LocalDate startsOn = LocalDate.of(2026, 1, 1);
        StaffLeadershipAppointment appointment = new StaffLeadershipAppointment(UUID.randomUUID(),
            StaffLeadershipPosition.HEAD_OF_DEPARTMENT, UUID.randomUUID(), null, null, startsOn,
            false, "Appointment approved", null, UUID.randomUUID());

        assertThat(appointment.isActiveOn(startsOn.minusDays(1))).isFalse();
        assertThat(appointment.isActiveOn(startsOn)).isTrue();
        assertThat(appointment.isActiveOn(startsOn.plusYears(1))).isTrue();
    }

    @Test
    void endingAppointmentRecordsEnderAndReasonAndCannotPrecedeStart() {
        LocalDate startsOn = LocalDate.of(2026, 1, 1);
        UUID actorId = UUID.randomUUID();
        StaffLeadershipAppointment appointment = new StaffLeadershipAppointment(UUID.randomUUID(),
            StaffLeadershipPosition.DEAN_OF_STUDENTS, null, null, null, startsOn,
            true, "Appointment approved", "MIN-2026-01", UUID.randomUUID());

        assertThatThrownBy(() -> appointment.end(startsOn.minusDays(1), "End", actorId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Appointment end date cannot be before its start date");

        appointment.end(startsOn.plusMonths(3), "Substantive appointment made", actorId);

        assertThat(appointment.getEndsOn()).isEqualTo(startsOn.plusMonths(3));
        assertThat(appointment.getEndedBy()).isEqualTo(actorId);
        assertThat(appointment.getEndedAt()).isNotNull();
        assertThat(appointment.getEndReason()).isEqualTo("Substantive appointment made");
        assertThat(appointment.isActiveOn(startsOn.plusMonths(3).plusDays(1))).isFalse();
        assertThatThrownBy(() -> appointment.end(startsOn.plusMonths(4), "Duplicate", actorId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Leadership appointment has already ended");
    }
}
