package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_actions")
public class ApprovalAction extends InstitutionScopedEntity {
    @Column(name = "instance_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID instanceId;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(name = "actor_user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;

    @Column(nullable = false, length = 30)
    private String decision;

    @Column(nullable = false, length = 500)
    private String comment;

    @Column(name = "acted_at", nullable = false)
    private Instant actedAt = Instant.now();

    protected ApprovalAction() {}

    public ApprovalAction(UUID instanceId, int stepOrder, UUID actorUserId, String decision, String comment) {
        this.instanceId = instanceId;
        this.stepOrder = stepOrder;
        this.actorUserId = actorUserId;
        this.decision = decision;
        this.comment = comment;
    }

    public UUID getInstanceId() { return instanceId; }
    public int getStepOrder() { return stepOrder; }
    public UUID getActorUserId() { return actorUserId; }
    public String getDecision() { return decision; }
    public String getComment() { return comment; }
    public Instant getActedAt() { return actedAt; }
}
