package com.server.TIMS.teaching.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorGroupAssignmentTest {
    @Test
    void revokedAssignmentCanBeReactivated() {
        TutorGroupAssignment assignment = assignment();
        assignment.revoke();

        assertFalse(assignment.isActive());
        assertNotNull(assignment.getRevokedAt());

        assignment.reactivate("Updated group name", UUID.randomUUID());

        assertTrue(assignment.isActive());
        assertNull(assignment.getRevokedAt());
    }

    @Test
    void activeAssignmentCannotBeRevokedTwice() {
        TutorGroupAssignment assignment = assignment();
        assignment.revoke();

        assertThrows(IllegalStateException.class, assignment::revoke);
    }

    private TutorGroupAssignment assignment() {
        return new TutorGroupAssignment("TUT-01", "Tutor Group 1",
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    }
}
