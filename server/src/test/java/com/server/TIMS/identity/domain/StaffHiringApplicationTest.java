package com.server.TIMS.identity.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StaffHiringApplicationTest {
    private final UUID vacancyId = UUID.randomUUID();
    private final UUID reviewerId = UUID.randomUUID();

    @Test
    void offerRequiresAndRetainsSystemAccessRolesThroughAcceptance() {
        StaffHiringApplication application = newApplication();
        application.shortlist("Qualified", reviewerId);
        application.markInterviewed("Interview completed", reviewerId);

        assertThatThrownBy(() -> application.offer("EMP-1", "Admissions Officer", "Admissions",
            List.of(), "FULL_TIME", "PERMANENT", "CTR-1", null,
            LocalDate.now(), null, null, "token-hash", Instant.now().plusSeconds(3600), reviewerId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("At least one access role must be assigned with the offer");

        application.offer("EMP-1", "Admissions Officer", "Admissions",
            List.of("ADMISSIONS_OFFICER"), "FULL_TIME", "PERMANENT", "CTR-1", null,
            LocalDate.now(), null, null, "token-hash", Instant.now().plusSeconds(3600), reviewerId);
        assertThat(application.getAccessRoleNames()).containsExactly("ADMISSIONS_OFFICER");

        application.accept(UUID.randomUUID());

        assertThat(application.getAccessRoleNames()).containsExactly("ADMISSIONS_OFFICER");
    }

    @Test
    void acceptedHireCanRecordAnAdditionalApprovedRole() {
        StaffHiringApplication application = newApplication();
        application.shortlist("Qualified", reviewerId);
        application.markInterviewed("Interview completed", reviewerId);
        application.offer("EMP-2", "Admissions Officer", "Admissions",
            List.of("ADMISSIONS_OFFICER"), "FULL_TIME", "PERMANENT", "CTR-2", null,
            LocalDate.now(), null, null, "token-hash", Instant.now().plusSeconds(3600), reviewerId);
        application.accept(UUID.randomUUID());

        UUID roleAssigner = UUID.randomUUID();
        application.assignAccessRoles(List.of("ADMISSIONS_OFFICER", "LECTURER"), roleAssigner);

        assertThat(application.getAccessRoleNames()).containsExactly("ADMISSIONS_OFFICER", "LECTURER");
        assertThat(application.getAccessRolesAssignedBy()).isEqualTo(roleAssigner);
    }

    private StaffHiringApplication newApplication() {
        return new StaffHiringApplication(vacancyId, "Amina", "Nsubuga",
            "amina@example.edu", null, "Application");
    }
}
