package com.server.TIMS.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StaffQualificationTest {
    @Test
    void updatesPendingQualificationDetails() {
        StaffQualification qualification = new StaffQualification(UUID.randomUUID(), "BSc", "Old University",
            "REF-1", LocalDate.of(2020, 1, 1), null, UUID.randomUUID());

        qualification.updateDetails("MSc", "New University", "REF-2",
            LocalDate.of(2022, 1, 1), LocalDate.of(2030, 1, 1));

        assertThat(qualification.getCredential()).isEqualTo("MSc");
        assertThat(qualification.getAwardingBody()).isEqualTo("New University");
        assertThat(qualification.getCredentialReference()).isEqualTo("REF-2");
        assertThat(qualification.getAwardedOn()).isEqualTo(LocalDate.of(2022, 1, 1));
        assertThat(qualification.getExpiresOn()).isEqualTo(LocalDate.of(2030, 1, 1));
    }

    @Test
    void preventsEditingReviewedQualification() {
        StaffQualification qualification = new StaffQualification(UUID.randomUUID(), "BSc", "University",
            null, null, null, UUID.randomUUID());
        qualification.verify(QualificationStatus.VERIFIED, "Confirmed", UUID.randomUUID());

        assertThatThrownBy(() -> qualification.updateDetails(
            "MSc", "University", null, null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Only pending credentials can be edited");
    }
}
