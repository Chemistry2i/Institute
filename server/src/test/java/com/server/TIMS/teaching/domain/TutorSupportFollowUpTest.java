package com.server.TIMS.teaching.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TutorSupportFollowUpTest {
    @Test
    void followUpCanBeCompletedOnce() {
        UUID tutorId = UUID.randomUUID();
        TutorSupportFollowUp followUp = new TutorSupportFollowUp(
            UUID.randomUUID(), tutorId, UUID.randomUUID(), "Check-in", "Review attendance",
            null, tutorId);

        followUp.complete(tutorId, "Met with student");

        assertEquals(TutorFollowUpStatus.COMPLETED, followUp.getStatus());
        assertEquals(tutorId, followUp.getCompletedBy());
        assertNotNull(followUp.getCompletedAt());
        assertThrows(IllegalStateException.class, () -> followUp.complete(tutorId, "Second completion"));
    }
}
