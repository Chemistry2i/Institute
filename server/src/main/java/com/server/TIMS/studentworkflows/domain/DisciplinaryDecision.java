package com.server.TIMS.studentworkflows.domain;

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
@Table(name = "disciplinary_decisions")
public class DisciplinaryDecision extends InstitutionScopedEntity {
    @Column(name = "disciplinary_case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID disciplinaryCaseId;

    @Column(name = "hearing_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID hearingId;

    @Column(nullable = false, length = 1000)
    private String decision;

    @Column(length = 1000)
    private String sanction;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt = Instant.now();

    @Column(name = "appeal_deadline")
    private LocalDate appealDeadline;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DisciplinaryDecision() {}

    public DisciplinaryDecision(UUID disciplinaryCaseId, UUID hearingId, String decision,
                                String sanction, UUID decidedBy, LocalDate appealDeadline) {
        this.disciplinaryCaseId = disciplinaryCaseId;
        this.hearingId = hearingId;
        this.decision = decision;
        this.sanction = sanction;
        this.decidedBy = decidedBy;
        this.appealDeadline = appealDeadline;
    }

    public UUID getDisciplinaryCaseId() { return disciplinaryCaseId; }
    public UUID getHearingId() { return hearingId; }
    public String getDecision() { return decision; }
    public String getSanction() { return sanction; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public LocalDate getAppealDeadline() { return appealDeadline; }
    public Instant getCreatedAt() { return createdAt; }
}
