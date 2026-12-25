package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admission_district_quotas")
public class AdmissionDistrictQuota extends InstitutionScopedEntity {
    @Column(nullable = false, length = 120)
    private String intake;

    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(nullable = false, length = 120)
    private String district;

    @Column(name = "sponsorship_scheme", nullable = false, length = 80)
    private String sponsorshipScheme = "DISTRICT_QUOTA";

    @Column(name = "seat_quota", nullable = false)
    private int seatQuota;

    @Column(name = "score_bonus", nullable = false, precision = 6, scale = 2)
    private BigDecimal scoreBonus = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AdmissionDistrictQuota() {}

    public AdmissionDistrictQuota(String intake, UUID programmeId, String district,
                                  String sponsorshipScheme, int seatQuota, BigDecimal scoreBonus) {
        this.intake = intake;
        this.programmeId = programmeId;
        this.district = district;
        this.sponsorshipScheme = sponsorshipScheme == null || sponsorshipScheme.isBlank()
            ? "DISTRICT_QUOTA" : sponsorshipScheme;
        this.seatQuota = Math.max(0, seatQuota);
        this.scoreBonus = scoreBonus == null ? BigDecimal.ZERO : scoreBonus;
        this.active = true;
    }

    public void update(int seatQuota, BigDecimal scoreBonus, boolean active) {
        this.seatQuota = Math.max(0, seatQuota);
        this.scoreBonus = scoreBonus == null ? BigDecimal.ZERO : scoreBonus;
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public String getIntake() { return intake; }
    public UUID getProgrammeId() { return programmeId; }
    public String getDistrict() { return district; }
    public String getSponsorshipScheme() { return sponsorshipScheme; }
    public int getSeatQuota() { return seatQuota; }
    public BigDecimal getScoreBonus() { return scoreBonus; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
