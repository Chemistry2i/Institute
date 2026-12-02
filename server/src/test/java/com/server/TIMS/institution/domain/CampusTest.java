package com.server.TIMS.institution.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CampusTest {
    @Test
    void campusCanBeCreatedAndUpdated() {
        Campus campus = new Campus("MAIN", "Main Campus", "Kampala");

        campus.update("Main Metropolitan Campus", "Kampala Central");
        campus.setActive(false);

        assertThat(campus.getCode()).isEqualTo("MAIN");
        assertThat(campus.getName()).isEqualTo("Main Metropolitan Campus");
        assertThat(campus.getLocation()).isEqualTo("Kampala Central");
        assertThat(campus.isActive()).isFalse();
    }
}
