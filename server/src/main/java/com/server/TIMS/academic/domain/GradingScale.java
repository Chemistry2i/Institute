package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "grading_scales")
public class GradingScale extends InstitutionScopedEntity {
    @Column(nullable = false, length = 24)
    private String code;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(name = "award_level", nullable = false, length = 40)
    private String awardLevel;
    @Column(name = "scale_type", nullable = false, length = 30)
    private String scaleType;
    @Column(name = "minimum_score", nullable = false, precision = 7, scale = 3)
    private BigDecimal minimumScore;
    @Column(name = "maximum_score", nullable = false, precision = 7, scale = 3)
    private BigDecimal maximumScore;
    @Column(name = "pass_mark", nullable = false, precision = 7, scale = 3)
    private BigDecimal passMark;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
    @Column(nullable = false)
    private boolean active = true;

    protected GradingScale() {}
    public GradingScale(String code, String name, String awardLevel, String scaleType,
                        BigDecimal minimumScore, BigDecimal maximumScore, BigDecimal passMark, LocalDate effectiveFrom) {
        this.code = code;
        this.name = name;
        this.awardLevel = awardLevel;
        this.scaleType = scaleType;
        this.minimumScore = minimumScore;
        this.maximumScore = maximumScore;
        this.passMark = passMark;
        this.effectiveFrom = effectiveFrom;
    }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAwardLevel() { return awardLevel; }
    public String getScaleType() { return scaleType; }
    public BigDecimal getMinimumScore() { return minimumScore; }
    public BigDecimal getMaximumScore() { return maximumScore; }
    public BigDecimal getPassMark() { return passMark; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public boolean isActive() { return active; }
    public void setName(String name) { this.name = name; }
    public void setAwardLevel(String awardLevel) { this.awardLevel = awardLevel; }
    public void setScaleType(String scaleType) { this.scaleType = scaleType; }
    public void setMinimumScore(BigDecimal minimumScore) { this.minimumScore = minimumScore; }
    public void setMaximumScore(BigDecimal maximumScore) { this.maximumScore = maximumScore; }
    public void setPassMark(BigDecimal passMark) { this.passMark = passMark; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public void setActive(boolean active) { this.active = active; }
}
