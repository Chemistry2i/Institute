package com.server.TIMS.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StaffProfileTest {
    @Test
    void terminationRequiresAnEndDate() {
        StaffProfile profile = new StaffProfile(UUID.randomUUID(), "EMP-001", "Lecturer",
            "Computing", "FULL_TIME", LocalDate.now().minusYears(1), null);

        assertThatThrownBy(() -> profile.changeEmploymentStatus(StaffEmploymentStatus.TERMINATED, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("An end date is required for terminated staff");
        assertThat(profile.getEmploymentStatus()).isEqualTo(StaffEmploymentStatus.ACTIVE);
    }

    @Test
    void canRecordTerminationEndDate() {
        StaffProfile profile = new StaffProfile(UUID.randomUUID(), "EMP-002", "Registrar",
            "Administration", "FULL_TIME", LocalDate.now().minusYears(2), null);
        LocalDate endDate = LocalDate.now();

        profile.changeEmploymentStatus(StaffEmploymentStatus.TERMINATED, endDate);

        assertThat(profile.getEmploymentStatus()).isEqualTo(StaffEmploymentStatus.TERMINATED);
        assertThat(profile.getEndDate()).isEqualTo(endDate);
    }
}
