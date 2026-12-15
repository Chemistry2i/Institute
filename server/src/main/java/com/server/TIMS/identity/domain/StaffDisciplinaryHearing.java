package com.server.TIMS.identity.domain;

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
@Table(name = "staff_disciplinary_hearings")
public class StaffDisciplinaryHearing extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(name = "hearing_date")
    private LocalDate hearingDate;

    @Column(name = "panel_members", length = 500)
    private String panelMembers;

    @Column(name = "outcome_notes", length = 2000)
    private String outcomeNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StaffDisciplinaryHearing() {}

    public StaffDisciplinaryHearing(UUID caseId, LocalDate hearingDate, String panelMembers, String outcomeNotes) {
        this.caseId = caseId;
        this.hearingDate = hearingDate;
        this.panelMembers = panelMembers;
        this.outcomeNotes = outcomeNotes;
    }

    public UUID getCaseId() { return caseId; }
    public LocalDate getHearingDate() { return hearingDate; }
    public String getPanelMembers() { return panelMembers; }
    public String getOutcomeNotes() { return outcomeNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
