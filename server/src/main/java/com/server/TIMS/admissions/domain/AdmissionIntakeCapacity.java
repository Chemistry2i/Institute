package com.server.TIMS.admissions.domain;

import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "admission_intake_capacities", uniqueConstraints = {
    @UniqueConstraint(name = "uq_admission_intake_programme", columnNames = {"intake_id", "programme_id"})
})
public class AdmissionIntakeCapacity extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "intake_id", nullable = false)
    private AdmissionIntake intake;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private Programme programme;

    @Column(name = "seat_capacity", nullable = false)
    private int seatCapacity;

    protected AdmissionIntakeCapacity() {
    }

    public AdmissionIntakeCapacity(AdmissionIntake intake, Programme programme, int seatCapacity) {
        this.intake = intake;
        this.programme = programme;
        this.seatCapacity = seatCapacity;
        if (intake.getInstitutionId() != null) {
            assignInstitutionId(intake.getInstitutionId());
        }
    }

    public Programme getProgramme() { return programme; }
    public int getSeatCapacity() { return seatCapacity; }
}
