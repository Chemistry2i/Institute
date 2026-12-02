package com.server.TIMS.academic.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(name = "academic_periods", uniqueConstraints = @UniqueConstraint(
    name = "uq_academic_periods_institution_period", columnNames = {"institution_id", "academic_year", "semester"}))
public class AcademicPeriod extends InstitutionScopedEntity {
    @Column(name = "academic_year", nullable = false, length = 9)
    private String academicYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Semester semester;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "registration_opens_on")
    private LocalDate registrationOpensOn;

    @Column(name = "registration_closes_on")
    private LocalDate registrationClosesOn;

    protected AcademicPeriod() {
    }

    public AcademicPeriod(String academicYear, Semester semester, LocalDate startsOn, LocalDate endsOn, boolean active) {
        if (endsOn.isBefore(startsOn)) {
            throw new IllegalArgumentException("Academic period end date must be after its start date");
        }
        this.academicYear = academicYear;
        this.semester = semester;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.active = active;
    }

    public String getAcademicYear() { return academicYear; }
    public Semester getSemester() { return semester; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public boolean isActive() { return active; }
    public LocalDate getRegistrationOpensOn() { return registrationOpensOn; }
    public LocalDate getRegistrationClosesOn() { return registrationClosesOn; }
    public void setRegistrationWindow(LocalDate opensOn, LocalDate closesOn) {
        if (opensOn != null && closesOn != null && closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Registration close date must not be before its open date");
        }
        this.registrationOpensOn = opensOn;
        this.registrationClosesOn = closesOn;
    }
    public void activate() { this.active = true; }
    public void deactivate() { this.active = false; }
}
