package com.server.TIMS.communications.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import com.server.TIMS.notifications.domain.NotificationCategory;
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
@Table(name = "communication_campaigns")
public class CommunicationCampaign extends InstitutionScopedEntity {
    @Column(nullable = false, length = 32)
    private String reference;

    @Column(nullable = false, length = 140)
    private String name;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "template_id", nullable = false, length = 36)
    private UUID templateId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationCategory category;

    @Column(name = "subject_template", nullable = false, length = 150)
    private String subjectTemplate;

    @Column(name = "body_template", nullable = false, length = 4000)
    private String bodyTemplate;

    @Column(name = "allowed_variables_json", nullable = false, length = 2000)
    private String allowedVariablesJson;

    @Column(name = "variables_json", nullable = false, length = 4000)
    private String variablesJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "audience_type", nullable = false, length = 20)
    private CommunicationAudienceType audienceType;

    @Column(name = "audience_role", length = 50)
    private String audienceRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CommunicationCampaignStatus status = CommunicationCampaignStatus.DRAFT;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", nullable = false, length = 36)
    private UUID createdBy;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "submitted_by", length = 36)
    private UUID submittedBy;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "decided_by", length = 36)
    private UUID decidedBy;

    @Column(name = "decision_note", nullable = false, length = 1200)
    private String decisionNote = "";

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "recipient_count", nullable = false)
    private int recipientCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CommunicationCampaign() { }

    public CommunicationCampaign(String reference, String name, UUID templateId, NotificationCategory category,
                                 String subjectTemplate, String bodyTemplate, String allowedVariablesJson,
                                 String variablesJson, CommunicationAudienceType audienceType, String audienceRole,
                                 UUID createdBy) {
        this.reference = reference;
        this.createdBy = createdBy;
        updateDraft(name, templateId, category, subjectTemplate, bodyTemplate, allowedVariablesJson, variablesJson,
            audienceType, audienceRole);
    }

    public void updateDraft(String name, UUID templateId, NotificationCategory category, String subjectTemplate,
                           String bodyTemplate, String allowedVariablesJson, String variablesJson,
                           CommunicationAudienceType audienceType, String audienceRole) {
        if (status != CommunicationCampaignStatus.DRAFT && status != CommunicationCampaignStatus.REJECTED) {
            throw new IllegalArgumentException("Only draft or rejected campaigns can be edited");
        }
        this.name = name;
        this.templateId = templateId;
        this.category = category;
        this.subjectTemplate = subjectTemplate;
        this.bodyTemplate = bodyTemplate;
        this.allowedVariablesJson = allowedVariablesJson;
        this.variablesJson = variablesJson;
        this.audienceType = audienceType;
        this.audienceRole = audienceRole;
        this.status = CommunicationCampaignStatus.DRAFT;
        this.submittedBy = null;
        this.decidedBy = null;
        this.decisionNote = "";
        this.scheduledAt = null;
        this.updatedAt = Instant.now();
    }

    public void submit(UUID actorId) {
        if (status != CommunicationCampaignStatus.DRAFT && status != CommunicationCampaignStatus.REJECTED) {
            throw new IllegalArgumentException("Only draft or rejected campaigns can be submitted");
        }
        status = CommunicationCampaignStatus.PENDING_APPROVAL;
        submittedBy = actorId;
        decidedBy = null;
        decisionNote = "";
        updatedAt = Instant.now();
    }

    public void decide(UUID actorId, boolean approved, String note) {
        if (status != CommunicationCampaignStatus.PENDING_APPROVAL) {
            throw new IllegalArgumentException("Only campaigns awaiting approval can be decided");
        }
        if (createdBy.equals(actorId)) {
            throw new IllegalArgumentException("Campaign authors cannot approve their own campaigns");
        }
        status = approved ? CommunicationCampaignStatus.APPROVED : CommunicationCampaignStatus.REJECTED;
        decidedBy = actorId;
        decisionNote = note;
        updatedAt = Instant.now();
    }

    public void schedule(Instant at) {
        if (status != CommunicationCampaignStatus.APPROVED) {
            throw new IllegalArgumentException("Only approved campaigns can be scheduled");
        }
        if (at == null || !at.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Campaign schedule must be in the future");
        }
        scheduledAt = at;
        status = CommunicationCampaignStatus.SCHEDULED;
        updatedAt = Instant.now();
    }

    public void dispatch(Instant at, int recipients) {
        if (status != CommunicationCampaignStatus.APPROVED && status != CommunicationCampaignStatus.SCHEDULED) {
            throw new IllegalArgumentException("Only approved or scheduled campaigns can be dispatched");
        }
        if (status == CommunicationCampaignStatus.SCHEDULED && scheduledAt.isAfter(at)) {
            throw new IllegalArgumentException("Campaign is not due for dispatch");
        }
        if (recipients < 1) {
            throw new IllegalArgumentException("No eligible recipients have enabled email notifications");
        }
        recipientCount = recipients;
        dispatchedAt = at;
        status = CommunicationCampaignStatus.DISPATCHED;
        updatedAt = at;
    }

    public void cancel() {
        if (status != CommunicationCampaignStatus.SCHEDULED) {
            throw new IllegalArgumentException("Only scheduled campaigns can be cancelled");
        }
        status = CommunicationCampaignStatus.CANCELLED;
        updatedAt = Instant.now();
    }

    public void cancel(String reason) {
        cancel();
        decisionNote = reason;
        updatedAt = Instant.now();
    }

    public String getReference() { return reference; }
    public String getName() { return name; }
    public UUID getTemplateId() { return templateId; }
    public NotificationCategory getCategory() { return category; }
    public String getSubjectTemplate() { return subjectTemplate; }
    public String getBodyTemplate() { return bodyTemplate; }
    public String getAllowedVariablesJson() { return allowedVariablesJson; }
    public String getVariablesJson() { return variablesJson; }
    public CommunicationAudienceType getAudienceType() { return audienceType; }
    public String getAudienceRole() { return audienceRole; }
    public CommunicationCampaignStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getSubmittedBy() { return submittedBy; }
    public UUID getDecidedBy() { return decidedBy; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getDispatchedAt() { return dispatchedAt; }
    public int getRecipientCount() { return recipientCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
