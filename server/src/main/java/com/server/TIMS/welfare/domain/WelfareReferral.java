package com.server.TIMS.welfare.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "welfare_referrals")
public class WelfareReferral extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(name = "service_name", nullable = false, length = 160)
    private String serviceName;

    @Column(nullable = false, length = 1200)
    private String reason;

    @Column(name = "resolution_note", nullable = false, length = 1200)
    private String resolutionNote = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WelfareReferralStatus status = WelfareReferralStatus.PENDING;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WelfareReferral() {}

    public WelfareReferral(UUID caseId, String serviceName, String reason, UUID createdBy) {
        this.caseId = caseId;
        this.serviceName = serviceName;
        this.reason = reason;
        this.createdBy = createdBy;
    }

    public UUID getCaseId() { return caseId; }
    public String getServiceName() { return serviceName; }
    public String getReason() { return reason; }
    public String getResolutionNote() { return resolutionNote; }
    public WelfareReferralStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void decide(WelfareReferralStatus status, String resolutionNote) {
        if (this.status == WelfareReferralStatus.COMPLETED || this.status == WelfareReferralStatus.DECLINED
            || this.status == WelfareReferralStatus.CANCELLED) {
            throw new IllegalArgumentException("Completed or cancelled referrals cannot be changed");
        }
        if (status == WelfareReferralStatus.PENDING) {
            throw new IllegalArgumentException("A referral decision must update its status");
        }
        if (this.status == WelfareReferralStatus.ACCEPTED
            && status != WelfareReferralStatus.COMPLETED && status != WelfareReferralStatus.CANCELLED) {
            throw new IllegalArgumentException("Accepted referrals can only be completed or cancelled");
        }
        this.status = status;
        this.resolutionNote = resolutionNote;
    }
}
