package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "registration_periods")
public class RegistrationPeriod extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "period_label", nullable = false, length = 120)
    private String periodLabel;

    @Column(name = "opens_on", nullable = false)
    private LocalDate opensOn;

    @Column(name = "closes_on", nullable = false)
    private LocalDate closesOn;

    @Column(name = "late_closes_on")
    private LocalDate lateClosesOn;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RegistrationPeriod() {
    }

    public RegistrationPeriod(UUID academicPeriodId, String periodLabel, LocalDate opensOn,
                              LocalDate closesOn, LocalDate lateClosesOn, boolean active, String notes) {
        this.academicPeriodId = academicPeriodId;
        this.periodLabel = periodLabel;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.lateClosesOn = lateClosesOn;
        this.active = active;
        this.notes = notes;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void updateDates(LocalDate opensOn, LocalDate closesOn, LocalDate lateClosesOn, String notes) {
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.lateClosesOn = lateClosesOn;
        this.notes = notes;
    }

    public boolean isOpenOn(LocalDate date) {
        if (!active) return false;
        LocalDate effectiveClose = lateClosesOn != null ? lateClosesOn : closesOn;
        return !date.isBefore(opensOn) && !date.isAfter(effectiveClose);
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getPeriodLabel() { return periodLabel; }
    public LocalDate getOpensOn() { return opensOn; }
    public LocalDate getClosesOn() { return closesOn; }
    public LocalDate getLateClosesOn() { return lateClosesOn; }
    public boolean isActive() { return active; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
