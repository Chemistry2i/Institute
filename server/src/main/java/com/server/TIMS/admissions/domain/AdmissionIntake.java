package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "admission_intakes", uniqueConstraints = @UniqueConstraint(
    name = "uq_admission_intakes_institution_name", columnNames = {"institution_id", "name"}))
public class AdmissionIntake extends InstitutionScopedEntity {
    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "opens_on", nullable = false)
    private LocalDate opensOn;

    @Column(name = "closes_on", nullable = false)
    private LocalDate closesOn;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "academic_period_id", length = 36)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "application_fee_amount", nullable = false, precision = 14, scale = 2)
    private java.math.BigDecimal applicationFeeAmount = java.math.BigDecimal.ZERO;

    @OneToMany(mappedBy = "intake", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionIntakeCapacity> programmeCapacities = new ArrayList<>();

    protected AdmissionIntake() {
    }

    public AdmissionIntake(String name, LocalDate opensOn, LocalDate closesOn, boolean active) {
        this(name, opensOn, closesOn, active, java.math.BigDecimal.ZERO);
    }

    public AdmissionIntake(String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                           java.math.BigDecimal applicationFeeAmount) {
        if (closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Intake closing date must be on or after its opening date");
        }
        if (applicationFeeAmount == null || applicationFeeAmount.signum() < 0) {
            throw new IllegalArgumentException("Application fee must be zero or a positive amount");
        }
        this.name = name;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.active = active;
        this.applicationFeeAmount = applicationFeeAmount;
    }

    public String getName() { return name; }
    public LocalDate getOpensOn() { return opensOn; }
    public LocalDate getClosesOn() { return closesOn; }
    public boolean isActive() { return active; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    @Column(name = "campus_id", length = 36)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private UUID campusId;
    public UUID getCampusId() { return campusId; }
    public void assignCampus(UUID campusId) { this.campusId = campusId; }
    public java.math.BigDecimal getApplicationFeeAmount() { return applicationFeeAmount; }
    public List<AdmissionIntakeCapacity> getProgrammeCapacities() { return programmeCapacities; }

    public void update(String name, LocalDate opensOn, LocalDate closesOn, boolean active) {
        update(name, opensOn, closesOn, active, applicationFeeAmount);
    }

    public void update(String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                       java.math.BigDecimal applicationFeeAmount) {
        if (closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Intake closing date must be on or after its opening date");
        }
        if (applicationFeeAmount == null || applicationFeeAmount.signum() < 0) {
            throw new IllegalArgumentException("Application fee must be zero or a positive amount");
        }
        this.name = name;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.active = active;
        this.applicationFeeAmount = applicationFeeAmount;
        programmeCapacities.clear();
    }

    public void assignAcademicPeriod(UUID academicPeriodId) {
        this.academicPeriodId = java.util.Objects.requireNonNull(academicPeriodId, "academicPeriodId");
    }

    public void changeStatus(boolean active) {
        this.active = active;
    }

    public void addProgrammeCapacity(com.server.TIMS.academic.domain.Programme programme, int seats) {
        programmeCapacities.add(new AdmissionIntakeCapacity(this, programme, seats));
    }
}
