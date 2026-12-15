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
@Table(name = "staff_disciplinary_decisions")
public class StaffDisciplinaryDecision extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(nullable = false, length = 200)
    private String sanction;

    @Column(name = "decision_note", length = 2000)
    private String decisionNote;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "appeal_deadline")
    private LocalDate appealDeadline;

    @Column(name = "appeal_status", nullable = false, length = 30)
    private String appealStatus = "NONE";

    @Column(name = "appeal_note", length = 2000)
    private String appealNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StaffDisciplinaryDecision() {}

    public StaffDisciplinaryDecision(UUID caseId, String sanction, String decisionNote, UUID decidedBy,
                                     LocalDate appealDeadline) {
        this.caseId = caseId;
        this.sanction = sanction;
        this.decisionNote = decisionNote;
        this.decidedBy = decidedBy;
        this.decidedAt = Instant.now();
        this.appealDeadline = appealDeadline;
    }

    public UUID getCaseId() { return caseId; }
    public String getSanction() { return sanction; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public LocalDate getAppealDeadline() { return appealDeadline; }
    public String getAppealStatus() { return appealStatus; }
    public String getAppealNote() { return appealNote; }
    public Instant getCreatedAt() { return createdAt; }

    public void fileAppeal(String note) {
        this.appealStatus = "FILED";
        this.appealNote = note;
    }
}
