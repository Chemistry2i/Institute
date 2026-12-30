package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_qualifications")
public class StaffQualification extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(nullable = false, length = 150)
    private String credential;
    @Column(name = "awarding_body", nullable = false, length = 150)
    private String awardingBody;
    @Column(name = "credential_reference", length = 100)
    private String credentialReference;
    @Column(name = "awarded_on")
    private LocalDate awardedOn;
    @Column(name = "expires_on")
    private LocalDate expiresOn;
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private QualificationStatus verificationStatus = QualificationStatus.PENDING;
    @Column(name = "verification_note", length = 1000)
    private String verificationNote;
    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;
    @Column(name = "verified_at")
    private Instant verifiedAt;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffQualification() {}

    public StaffQualification(UUID accountId, String credential, String awardingBody,
                              String credentialReference, LocalDate awardedOn, LocalDate expiresOn,
                              UUID createdBy) {
        this.accountId = accountId;
        this.credential = credential;
        this.awardingBody = awardingBody;
        this.credentialReference = credentialReference;
        this.awardedOn = awardedOn;
        this.expiresOn = expiresOn;
        this.createdBy = createdBy;
    }

    public UUID getAccountId() { return accountId; }
    public String getCredential() { return credential; }
    public String getAwardingBody() { return awardingBody; }
    public String getCredentialReference() { return credentialReference; }
    public LocalDate getAwardedOn() { return awardedOn; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public QualificationStatus getVerificationStatus() { return verificationStatus; }
    public String getVerificationNote() { return verificationNote; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateDetails(String credential, String awardingBody, String credentialReference,
                              LocalDate awardedOn, LocalDate expiresOn) {
        if (verificationStatus != QualificationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending credentials can be edited");
        }
        this.credential = credential;
        this.awardingBody = awardingBody;
        this.credentialReference = credentialReference;
        this.awardedOn = awardedOn;
        this.expiresOn = expiresOn;
    }

    public void verify(QualificationStatus status, String note, UUID actorId) {
        if (status == QualificationStatus.PENDING) {
            throw new IllegalArgumentException("Qualification review must be verified or rejected");
        }
        verificationStatus = status;
        verificationNote = note;
        verifiedBy = actorId;
        verifiedAt = Instant.now();
    }
}
