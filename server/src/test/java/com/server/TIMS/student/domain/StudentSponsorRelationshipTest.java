package com.server.TIMS.student.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StudentSponsorRelationshipTest {
    @Test
    void consentCanBeRevokedAndRecordsBothTimes() {
        StudentSponsorRelationship relationship = pendingRelationship();

        relationship.consent();
        relationship.revoke();

        assertEquals(SponsorConsentStatus.REVOKED, relationship.getConsentStatus());
        assertNotNull(relationship.getConsentedAt());
        assertNotNull(relationship.getRevokedAt());
    }

    @Test
    void declinedRelationshipCanBeRequestedAgain() {
        StudentSponsorRelationship relationship = pendingRelationship();
        relationship.decline();

        relationship.requestAgain(UUID.randomUUID(), SponsorRelationshipType.GUARDIAN);

        assertEquals(SponsorConsentStatus.PENDING, relationship.getConsentStatus());
        assertEquals(SponsorRelationshipType.GUARDIAN, relationship.getRelationshipType());
        assertNull(relationship.getDeclinedAt());
    }

    @Test
    void consentIsOnlyAllowedWhilePending() {
        StudentSponsorRelationship relationship = pendingRelationship();
        relationship.decline();

        assertThrows(IllegalStateException.class, relationship::consent);
    }

    private StudentSponsorRelationship pendingRelationship() {
        return new StudentSponsorRelationship(UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID(), SponsorRelationshipType.PARENT);
    }
}
