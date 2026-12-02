package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "student_sponsor_relationships", uniqueConstraints = {
    @UniqueConstraint(name = "uq_student_sponsor_relationship", columnNames = {"institution_id", "student_id", "sponsor_account_id"})
})
public class StudentSponsorRelationship extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "sponsor_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sponsorAccountId;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship_type", nullable = false, length = 20)
    private SponsorRelationshipType relationshipType;

    @Enumerated(EnumType.STRING)
    @Column(name = "consent_status", nullable = false, length = 20)
    private SponsorConsentStatus consentStatus = SponsorConsentStatus.PENDING;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "consented_at")
    private Instant consentedAt;

    @Column(name = "declined_at")
    private Instant declinedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected StudentSponsorRelationship() {}

    public StudentSponsorRelationship(UUID studentId, UUID sponsorAccountId, UUID requestedBy,
                                     SponsorRelationshipType relationshipType) {
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        this.sponsorAccountId = Objects.requireNonNull(sponsorAccountId, "sponsorAccountId");
        this.requestedBy = Objects.requireNonNull(requestedBy, "requestedBy");
        this.relationshipType = Objects.requireNonNull(relationshipType, "relationshipType");
    }

    public UUID getStudentId() { return studentId; }
    public UUID getSponsorAccountId() { return sponsorAccountId; }
    public UUID getRequestedBy() { return requestedBy; }
    public SponsorRelationshipType getRelationshipType() { return relationshipType; }
    public SponsorConsentStatus getConsentStatus() { return consentStatus; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getConsentedAt() { return consentedAt; }
    public Instant getDeclinedAt() { return declinedAt; }
    public Instant getRevokedAt() { return revokedAt; }

    public void requestAgain(UUID actorId, SponsorRelationshipType relationshipType) {
        if (consentStatus != SponsorConsentStatus.DECLINED && consentStatus != SponsorConsentStatus.REVOKED) {
            throw new IllegalStateException("Only a declined or revoked relationship can be requested again");
        }
        this.requestedBy = Objects.requireNonNull(actorId, "actorId");
        this.relationshipType = Objects.requireNonNull(relationshipType, "relationshipType");
        this.consentStatus = SponsorConsentStatus.PENDING;
        this.requestedAt = Instant.now();
        this.consentedAt = null;
        this.declinedAt = null;
        this.revokedAt = null;
    }

    public void consent() {
        requirePending();
        this.consentStatus = SponsorConsentStatus.CONSENTED;
        this.consentedAt = Instant.now();
    }

    public void decline() {
        requirePending();
        this.consentStatus = SponsorConsentStatus.DECLINED;
        this.declinedAt = Instant.now();
    }

    public void revoke() {
        if (consentStatus != SponsorConsentStatus.CONSENTED) {
            throw new IllegalStateException("Only consented relationships can be revoked");
        }
        this.consentStatus = SponsorConsentStatus.REVOKED;
        this.revokedAt = Instant.now();
    }

    private void requirePending() {
        if (consentStatus != SponsorConsentStatus.PENDING) {
            throw new IllegalStateException("Only pending relationships can be decided");
        }
    }
}
