package com.server.TIMS.communications.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.communications.api.CommunicationCampaignDtos;
import com.server.TIMS.communications.domain.CommunicationAudienceType;
import com.server.TIMS.communications.domain.CommunicationCampaign;
import com.server.TIMS.communications.domain.CommunicationCampaignStatus;
import com.server.TIMS.communications.repository.CommunicationCampaignRepository;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.notifications.domain.NotificationChannelStatus;
import com.server.TIMS.notifications.domain.NotificationDelivery;
import com.server.TIMS.notifications.domain.NotificationTemplate;
import com.server.TIMS.notifications.repository.NotificationDeliveryRepository;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.notifications.repository.NotificationTemplateRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CommunicationCampaignService {
    private final CommunicationCampaignRepository campaigns;
    private final NotificationTemplateRepository templates;
    private final NotificationRepository notifications;
    private final NotificationDeliveryRepository deliveries;
    private final UserAccountRepository accounts;
    private final RoleRepository roles;
    private final NotificationService notificationService;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public CommunicationCampaignService(CommunicationCampaignRepository campaigns,
                                       NotificationTemplateRepository templates,
                                       NotificationRepository notifications,
                                       NotificationDeliveryRepository deliveries,
                                       UserAccountRepository accounts, RoleRepository roles,
                                       NotificationService notificationService, AuditService audit,
                                       ObjectMapper objectMapper) {
        this.campaigns = campaigns;
        this.templates = templates;
        this.notifications = notifications;
        this.deliveries = deliveries;
        this.accounts = accounts;
        this.roles = roles;
        this.notificationService = notificationService;
        this.audit = audit;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public CommunicationCampaignDtos.AudienceResponse audiences() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<CommunicationCampaignDtos.AudienceOption> options = new ArrayList<>();
        options.add(new CommunicationCampaignDtos.AudienceOption(CommunicationAudienceType.ALL_ACTIVE, null,
            "All active accounts", accounts.countByInstitutionIdAndActiveTrue(institutionId)));
        roles.findAllByInstitutionIdIsNullOrInstitutionId(institutionId).stream()
            .sorted((left, right) -> left.getDisplayName().compareToIgnoreCase(right.getDisplayName()))
            .map(role -> new CommunicationCampaignDtos.AudienceOption(CommunicationAudienceType.ROLE,
                role.getName(), role.getDisplayName(),
                accounts.countActiveByInstitutionAndRole(institutionId, role.getName())))
            .filter(option -> option.activeRecipients() > 0)
            .forEach(options::add);
        return new CommunicationCampaignDtos.AudienceResponse(options);
    }

    @Transactional(readOnly = true)
    public List<CommunicationCampaignDtos.CampaignResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return campaigns.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(campaign -> response(campaign, institutionId)).toList();
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse create(CommunicationCampaignDtos.DraftRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        NotificationTemplate template = activeTemplate(request.templateId(), institutionId);
        String roleName = validateAudience(request.audienceType(), request.audienceRole());
        notificationService.validateCampaignContent(template.getSubjectTemplate(), template.getBodyTemplate(),
            template.getAllowedVariables(), request.variables());
        CommunicationCampaign campaign = new CommunicationCampaign(
            "CMP-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
            required(request.name()), template.getId(), template.getCategory(), template.getSubjectTemplate(),
            template.getBodyTemplate(), writeJson(template.getAllowedVariables()), writeJson(nonNullVariables(request.variables())),
            request.audienceType(), roleName, actorId);
        campaign.assignInstitutionId(institutionId);
        campaigns.save(campaign);
        audit.record(actorId, "CREATE", "COMMUNICATION_CAMPAIGN", campaign.getId().toString(),
            "Communication campaign draft created: " + campaign.getReference());
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse update(UUID id, CommunicationCampaignDtos.DraftRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        CommunicationCampaign campaign = campaigns.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Communication campaign not found"));
        requireAuthor(campaign, actorId);
        NotificationTemplate template = activeTemplate(request.templateId(), institutionId);
        String roleName = validateAudience(request.audienceType(), request.audienceRole());
        notificationService.validateCampaignContent(template.getSubjectTemplate(), template.getBodyTemplate(),
            template.getAllowedVariables(), request.variables());
        campaign.updateDraft(required(request.name()), template.getId(), template.getCategory(),
            template.getSubjectTemplate(), template.getBodyTemplate(), writeJson(template.getAllowedVariables()),
            writeJson(nonNullVariables(request.variables())), request.audienceType(), roleName);
        audit.record(actorId, "UPDATE", "COMMUNICATION_CAMPAIGN", id.toString(),
            "Communication campaign draft updated");
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse submit(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        CommunicationCampaign campaign = locked(id, institutionId);
        requireAuthor(campaign, actorId);
        campaign.submit(actorId);
        audit.record(actorId, "SUBMIT", "COMMUNICATION_CAMPAIGN", id.toString(),
            "Communication campaign submitted for independent approval");
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse decide(UUID id, CommunicationCampaignDtos.DecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (!request.approved() && (request.note() == null || request.note().isBlank())) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        CommunicationCampaign campaign = locked(id, institutionId);
        campaign.decide(actorId, request.approved(), clean(request.note()));
        audit.record(actorId, request.approved() ? "APPROVE" : "REJECT",
            "COMMUNICATION_CAMPAIGN", id.toString(),
            "Campaign decision recorded: " + request.approved());
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse dispatch(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CommunicationCampaign campaign = locked(id, institutionId);
        dispatch(campaign, institutionId, actorId());
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse schedule(
        UUID id, CommunicationCampaignDtos.ScheduleRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        CommunicationCampaign campaign = locked(id, institutionId);
        campaign.schedule(request.scheduledAt());
        audit.record(actorId, "SCHEDULE", "COMMUNICATION_CAMPAIGN", id.toString(),
            "Approved campaign scheduled for " + request.scheduledAt());
        return response(campaign, institutionId);
    }

    @Transactional
    public CommunicationCampaignDtos.CampaignResponse cancel(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        CommunicationCampaign campaign = locked(id, institutionId);
        campaign.cancel();
        audit.record(actorId, "CANCEL", "COMMUNICATION_CAMPAIGN", id.toString(),
            "Scheduled campaign cancelled");
        return response(campaign, institutionId);
    }

    @Transactional
    public void dispatchDueCampaigns() {
        Instant now = Instant.now();
        for (CommunicationCampaign campaign : campaigns.lockDueCampaigns(
            CommunicationCampaignStatus.SCHEDULED, now, PageRequest.of(0, 20))) {
            UUID institutionId = campaign.getInstitutionId();
            List<UserAccount> recipients = recipients(campaign, institutionId);
            List<String> allowedVariables = readJsonList(campaign.getAllowedVariablesJson());
            Map<String, String> variables = readJsonMap(campaign.getVariablesJson());
            String invalidContent = notificationService.validateCampaignRecipients(institutionId,
                campaign.getCategory(), campaign.getSubjectTemplate(), campaign.getBodyTemplate(),
                allowedVariables, variables, recipients);
            if (invalidContent != null) {
                campaign.cancel("Scheduled dispatch cancelled: " + invalidContent);
                audit.recordForInstitution(institutionId, campaign.getCreatedBy(), "CANCEL",
                    "COMMUNICATION_CAMPAIGN", campaign.getId().toString(),
                    campaign.getDecisionNote());
                continue;
            }
            int queuedCount = queue(campaign, institutionId, recipients, now);
            if (queuedCount == 0) {
                campaign.cancel("Scheduled dispatch cancelled because no audience accounts currently allow email notifications");
                audit.recordForInstitution(institutionId, campaign.getCreatedBy(), "CANCEL",
                    "COMMUNICATION_CAMPAIGN", campaign.getId().toString(),
                    campaign.getDecisionNote());
                continue;
            }
            campaign.dispatch(now, queuedCount);
            audit.recordForInstitution(institutionId, campaign.getCreatedBy(), "DISPATCH",
                "COMMUNICATION_CAMPAIGN", campaign.getId().toString(),
                "Scheduled campaign queued for " + queuedCount + " recipients");
        }
    }

    private void dispatch(CommunicationCampaign campaign, UUID institutionId, UUID actorId) {
        List<UserAccount> recipients = recipients(campaign, institutionId);
        String invalidContent = notificationService.validateCampaignRecipients(institutionId,
            campaign.getCategory(), campaign.getSubjectTemplate(), campaign.getBodyTemplate(),
            readJsonList(campaign.getAllowedVariablesJson()), readJsonMap(campaign.getVariablesJson()), recipients);
        if (invalidContent != null) throw new IllegalArgumentException(invalidContent);
        int queuedCount = queue(campaign, institutionId, recipients, Instant.now());
        campaign.dispatch(Instant.now(), queuedCount);
        audit.record(actorId, "DISPATCH", "COMMUNICATION_CAMPAIGN", campaign.getId().toString(),
            "Campaign queued for " + queuedCount + " recipients");
    }

    private int queue(CommunicationCampaign campaign, UUID institutionId, List<UserAccount> recipients, Instant at) {
        return notificationService.queueCampaign(campaign.getId(), institutionId, campaign.getTemplateId(),
            campaign.getCategory(), campaign.getSubjectTemplate(), campaign.getBodyTemplate(),
            readJsonList(campaign.getAllowedVariablesJson()), readJsonMap(campaign.getVariablesJson()),
            campaign.getCreatedBy(), at, recipients);
    }

    private List<UserAccount> recipients(CommunicationCampaign campaign, UUID institutionId) {
        if (campaign.getAudienceType() == CommunicationAudienceType.ALL_ACTIVE) {
            return accounts.findActiveByInstitution(institutionId);
        }
        return accounts.findActiveByInstitutionAndRole(institutionId, campaign.getAudienceRole());
    }

    private CommunicationCampaignDtos.CampaignResponse response(CommunicationCampaign campaign, UUID institutionId) {
        List<com.server.TIMS.notifications.domain.Notification> notificationsForCampaign =
            notifications.findAllByInstitutionIdAndCampaignIdOrderByCreatedAtAsc(institutionId, campaign.getId());
        List<UUID> notificationIds = notificationsForCampaign.stream()
            .map(com.server.TIMS.notifications.domain.Notification::getId).toList();
        List<NotificationDelivery> deliveryRows = notificationIds.isEmpty() ? List.of()
            : deliveries.findAllByInstitutionIdAndNotificationIdIn(institutionId, notificationIds);
        Map<NotificationChannelStatus, Long> counts = new HashMap<>();
        deliveryRows.forEach(delivery -> counts.merge(delivery.getStatus(), 1L, Long::sum));
        long estimatedAudience = campaign.getAudienceType() == CommunicationAudienceType.ALL_ACTIVE
            ? accounts.countByInstitutionIdAndActiveTrue(institutionId)
            : accounts.countActiveByInstitutionAndRole(institutionId, campaign.getAudienceRole());
        return new CommunicationCampaignDtos.CampaignResponse(campaign.getId(), campaign.getReference(),
            campaign.getName(), campaign.getTemplateId(), campaign.getCategory(), campaign.getAudienceType(),
            campaign.getAudienceRole(), campaign.getStatus(), campaign.getCreatedBy(), campaign.getSubmittedBy(),
            campaign.getDecidedBy(), campaign.getDecisionNote(), campaign.getScheduledAt(), campaign.getDispatchedAt(),
            estimatedAudience, campaign.getRecipientCount(),
            count(counts, NotificationChannelStatus.QUEUE) + count(counts, NotificationChannelStatus.PROCESSING),
            count(counts, NotificationChannelStatus.SENT), count(counts, NotificationChannelStatus.DELIVERED),
            count(counts, NotificationChannelStatus.FAILED), readJsonMap(campaign.getVariablesJson()),
            campaign.getCreatedAt(), campaign.getUpdatedAt());
    }

    private CommunicationCampaign locked(UUID id, UUID institutionId) {
        return campaigns.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Communication campaign not found"));
    }

    private NotificationTemplate activeTemplate(UUID id, UUID institutionId) {
        return templates.findByIdAndInstitutionId(id, institutionId)
            .filter(NotificationTemplate::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active notification template not found"));
    }

    private String validateAudience(CommunicationAudienceType type, String roleName) {
        if (type == CommunicationAudienceType.ALL_ACTIVE) {
            if (roleName != null && !roleName.isBlank()) {
                throw new IllegalArgumentException("All-active audience cannot include a role");
            }
            return null;
        }
        String normalized = required(roleName);
        UUID institutionId = TenantContext.requireInstitutionId();
        roles.findById(normalized)
            .filter(role -> role.getInstitutionId() == null || role.getInstitutionId().equals(institutionId))
            .orElseThrow(() -> new IllegalArgumentException("Audience role not found"));
        return normalized;
    }

    private void requireAuthor(CommunicationCampaign campaign, UUID actorId) {
        if (!campaign.getCreatedBy().equals(actorId)) {
            throw new IllegalArgumentException("Only the campaign author can edit or submit this draft");
        }
    }

    private long count(Map<NotificationChannelStatus, Long> counts, NotificationChannelStatus status) {
        return counts.getOrDefault(status, 0L);
    }

    private Map<String, String> nonNullVariables(Map<String, String> variables) {
        return variables == null ? Map.of() : variables;
    }

    private String writeJson(Object value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            if (json.length() > 4000) throw new IllegalArgumentException("Campaign template variables exceed the storage limit");
            return json;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Campaign template data could not be stored", exception);
        }
    }

    private List<String> readJsonList(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() { });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored campaign template variables are invalid", exception);
        }
    }

    private Map<String, String> readJsonMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() { });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored campaign variables are invalid", exception);
        }
    }

    private String required(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Required value is missing");
        return value.trim();
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }
}
