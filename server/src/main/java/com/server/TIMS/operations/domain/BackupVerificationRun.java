package com.server.TIMS.operations.domain;

import com.server.TIMS.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "backup_verification_runs")
public class BackupVerificationRun extends BaseEntity {
    @Column(nullable = false, length = 120)
    private String provider;
    @Column(nullable = false, length = 24)
    private String status;
    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;
    @Column(nullable = false, length = 1000)
    private String details = "";

    protected BackupVerificationRun() {}

    public BackupVerificationRun(String provider, String status, Instant verifiedAt, String details) {
        this.provider = provider;
        this.status = status;
        this.verifiedAt = verifiedAt;
        this.details = details == null ? "" : details;
    }

    public String getProvider() { return provider; }
    public String getStatus() { return status; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public String getDetails() { return details; }
}
