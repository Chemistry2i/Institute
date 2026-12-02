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
@Table(name = "admission_programme_choices", uniqueConstraints = {
    @UniqueConstraint(name = "uq_admission_choice_priority", columnNames = {"application_id", "priority"}),
    @UniqueConstraint(name = "uq_admission_choice_programme", columnNames = {"application_id", "programme_id"})
})
public class AdmissionProgrammeChoice extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private Programme programme;

    @Column(nullable = false)
    private int priority;

    protected AdmissionProgrammeChoice() {
    }

    public AdmissionProgrammeChoice(AdmissionApplication application, Programme programme, int priority) {
        this.application = application;
        this.programme = programme;
        this.priority = priority;
        if (application.getInstitutionId() != null) {
            assignInstitutionId(application.getInstitutionId());
        }
    }

    public Programme getProgramme() { return programme; }
    public int getPriority() { return priority; }
}
