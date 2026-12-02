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

    @OneToMany(mappedBy = "intake", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdmissionIntakeCapacity> programmeCapacities = new ArrayList<>();

    protected AdmissionIntake() {
    }

    public AdmissionIntake(String name, LocalDate opensOn, LocalDate closesOn, boolean active) {
        if (closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Intake closing date must be on or after its opening date");
        }
        this.name = name;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.active = active;
    }

    public String getName() { return name; }
    public LocalDate getOpensOn() { return opensOn; }
    public LocalDate getClosesOn() { return closesOn; }
    public boolean isActive() { return active; }
    public List<AdmissionIntakeCapacity> getProgrammeCapacities() { return programmeCapacities; }

    public void update(String name, LocalDate opensOn, LocalDate closesOn, boolean active) {
        if (closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Intake closing date must be on or after its opening date");
        }
        this.name = name;
        this.opensOn = opensOn;
        this.closesOn = closesOn;
        this.active = active;
        programmeCapacities.clear();
    }

    public void addProgrammeCapacity(com.server.TIMS.academic.domain.Programme programme, int seats) {
        programmeCapacities.add(new AdmissionIntakeCapacity(this, programme, seats));
    }
}
