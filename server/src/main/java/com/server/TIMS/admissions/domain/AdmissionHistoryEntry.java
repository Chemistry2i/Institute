package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admission_history")
public class AdmissionHistoryEntry extends InstitutionScopedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, length = 30)
    private String stage;

    @Column(name = "actor_type", nullable = false, length = 20)
    private String actorType;

    @Column(name = "actor_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();

    protected AdmissionHistoryEntry() {
    }

    public AdmissionHistoryEntry(AdmissionApplication application, String message, AdmissionStage stage,
                                 String actorType, UUID actorUserId) {
        this.application = application;
        this.message = message;
        this.stage = stage.name();
        this.actorType = actorType;
        this.actorUserId = actorUserId;
        if (application.getInstitutionId() != null) {
            assignInstitutionId(application.getInstitutionId());
        }
    }

    public String getMessage() { return message; }
    public String getStage() { return stage; }
    public String getActorType() { return actorType; }
    public UUID getActorUserId() { return actorUserId; }
    public Instant getOccurredAt() { return occurredAt; }
}
