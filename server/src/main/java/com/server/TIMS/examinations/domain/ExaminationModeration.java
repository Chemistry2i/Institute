package com.server.TIMS.examinations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "examination_moderations")
public class ExaminationModeration extends InstitutionScopedEntity {
    @Column(name = "examination_paper_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID examinationPaperId;

    @Column(name = "moderator_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID moderatorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_type", nullable = false, length = 20)
    private ModerationType moderationType;

    @Column(name = "observations", length = 3000)
    private String observations;

    @Column(name = "corrections", length = 3000)
    private String corrections;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ModerationStatus status = ModerationStatus.PENDING;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExaminationModeration() {}

    public ExaminationModeration(UUID examinationPaperId, UUID moderatorId,
                                 ModerationType moderationType, String observations) {
        this.examinationPaperId = examinationPaperId;
        this.moderatorId = moderatorId;
        this.moderationType = moderationType;
        this.observations = observations;
    }

    public UUID getExaminationPaperId() { return examinationPaperId; }
    public UUID getModeratorId() { return moderatorId; }
    public ModerationType getModerationType() { return moderationType; }
    public String getObservations() { return observations; }
    public String getCorrections() { return corrections; }
    public ModerationStatus getStatus() { return status; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void decide(UUID actorId, ModerationStatus status, String corrections) {
        if (this.status != ModerationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending moderations can be decided");
        }
        if (status != ModerationStatus.APPROVED && status != ModerationStatus.REJECTED && status != ModerationStatus.REQUIRES_REVISION) {
            throw new IllegalArgumentException("Invalid moderation decision status");
        }
        this.status = status;
        this.corrections = corrections;
        this.decidedBy = actorId;
        this.decidedAt = Instant.now();
    }
}
