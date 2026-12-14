package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "disciplinary_hearings")
public class DisciplinaryHearing extends InstitutionScopedEntity {
    @Column(name = "disciplinary_case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID disciplinaryCaseId;

    @Column(name = "hearing_at", nullable = false)
    private Instant scheduledAt;

    @Column(length = 160)
    private String venue;

    @Column(name = "committee_members", length = 1000)
    private String committeeMembers;

    @Column(length = 500)
    private String outcome;

    @Column(nullable = false, length = 30)
    private String status = "SCHEDULED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DisciplinaryHearing() {}

    public DisciplinaryHearing(UUID disciplinaryCaseId, Instant scheduledAt, String venue, String committeeMembers) {
        this.disciplinaryCaseId = disciplinaryCaseId;
        this.scheduledAt = scheduledAt;
        this.venue = venue;
        this.committeeMembers = committeeMembers;
    }

    public void updateHearing(String status, String outcome) {
        if (status != null) this.status = status;
        if (outcome != null) this.outcome = outcome;
    }

    public UUID getDisciplinaryCaseId() { return disciplinaryCaseId; }
    public Instant getScheduledAt() { return scheduledAt; }
    public String getVenue() { return venue; }
    public String getCommitteeMembers() { return committeeMembers; }
    public String getOutcome() { return outcome; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
