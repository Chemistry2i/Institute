package com.server.TIMS.notifications.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.domain.*;
import com.server.TIMS.notifications.repository.*;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotificationService {
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{([A-Za-z][A-Za-z0-9_]{0,39})}}");
    private static final int MAX_ATTEMPTS = 5;

    private final NotificationRepository notifications;
    private final NotificationDeliveryRepository deliveries;
    private final NotificationTemplateRepository templates;
    private final NotificationScheduleRepository schedules;
    private final NotificationPreferenceRepository preferences;
    private final NotificationCategoryPreferenceRepository categoryPreferences;
    private final UserAccountRepository accounts;
    private final AuditEventRepository auditEvents;
    private final AuditService audit;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NotificationService(NotificationRepository notifications, NotificationDeliveryRepository deliveries,
                               NotificationTemplateRepository templates, NotificationScheduleRepository schedules,
                               NotificationPreferenceRepository preferences,
                               NotificationCategoryPreferenceRepository categoryPreferences,
                               UserAccountRepository accounts, AuditEventRepository auditEvents,
                               AuditService audit) {
        this.notifications = notifications;
        this.deliveries = deliveries;
        this.templates = templates;
        this.schedules = schedules;
        this.preferences = preferences;
        this.categoryPreferences = categoryPreferences;
        this.accounts = accounts;
        this.auditEvents = auditEvents;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.TemplateResponse> templates() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return templates.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .map(this::templateResponse).toList();
    }

    @Transactional
    public NotificationDtos.TemplateResponse createTemplate(NotificationDtos.TemplateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String key = request.templateKey().trim();
        if (templates.findByInstitutionIdAndTemplateKeyIgnoreCase(institutionId, key).isPresent()) {
            throw new IllegalArgumentException("A notification template already uses that key");
        }
        validateTemplate(request.subjectTemplate(), request.bodyTemplate(), request.allowedVariables());
        NotificationTemplate template = new NotificationTemplate(key, request.name().trim(), request.category(),
            request.subjectTemplate().trim(), request.bodyTemplate().trim(), request.allowedVariables());
        template.assignInstitutionId(institutionId);
        templates.save(template);
        audit.record(actorId(), "CREATE", "NOTIFICATION_TEMPLATE", template.getId().toString(),
            "Notification template created: " + key);
        return templateResponse(template);
    }

    @Transactional
    public NotificationDtos.TemplateResponse updateTemplate(UUID id, NotificationDtos.TemplateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        NotificationTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification template not found"));
        templates.findByInstitutionIdAndTemplateKeyIgnoreCase(institutionId, request.templateKey().trim())
            .filter(existing -> !existing.getId().equals(id))
            .ifPresent(existing -> { throw new IllegalArgumentException("A notification template already uses that key"); });
        validateTemplate(request.subjectTemplate(), request.bodyTemplate(), request.allowedVariables());
        template.update(request.templateKey().trim(), request.name().trim(), request.category(), request.subjectTemplate().trim(),
            request.bodyTemplate().trim(), request.allowedVariables());
        audit.record(actorId(), "UPDATE", "NOTIFICATION_TEMPLATE", id.toString(),
            "Notification template updated: " + template.getTemplateKey());
        return templateResponse(template);
    }

    @Transactional
    public NotificationDtos.TemplateResponse setTemplateActive(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        NotificationTemplate template = templates.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification template not found"));
        template.setActive(active);
        audit.record(actorId(), active ? "ACTIVATE" : "ARCHIVE", "NOTIFICATION_TEMPLATE", id.toString(),
            active ? "Notification template activated" : "Notification template archived");
        return templateResponse(template);
    }

    @Transactional
    public NotificationDtos.Response create(NotificationDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ResolvedRecipient recipient = resolveRecipient(request.recipient(), request.phone(), request.channels(), institutionId);
        NotificationTemplate template = request.templateId() == null ? null : activeTemplate(request.templateId(), institutionId);
        NotificationCategory category = template == null ? NotificationCategory.GENERAL : template.getCategory();
        String subject = template == null ? requiredText(request.subject(), "Subject is required")
            : render(template.getSubjectTemplate(), template, recipient.account(), request.variables());
        String body = template == null ? requiredText(request.body(), "Message body is required")
            : render(template.getBodyTemplate(), template, recipient.account(), request.variables());
        validateRenderedContent(subject, body);
        validatePreferences(recipient.accountId(), category, request.channels(), institutionId);

        Instant scheduledAt = request.scheduledAt() == null ? Instant.now() : request.scheduledAt();
        Notification notification = new Notification(recipient.accountId(), recipient.email(), recipient.phone(),
            subject, body, category, template == null ? null : template.getId(), null, actorId());
        notification.setScheduledAt(scheduledAt);
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        for (NotificationChannel channel : distinctChannels(request.channels())) {
            String address = channel == NotificationChannel.EMAIL ? recipient.email() : recipient.phone();
            NotificationDelivery delivery = new NotificationDelivery(notification.getId(), channel, address);
            delivery.assignInstitutionId(institutionId);
            delivery.scheduleFor(scheduledAt);
            deliveries.save(delivery);
        }
        notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(institutionId, notification.getId()));
        audit.record(actorId(), scheduledAt.isAfter(Instant.now()) ? "SCHEDULE" : "QUEUE",
            "NOTIFICATION", notification.getId().toString(),
            "Notification created with " + String.join(", ", distinctChannels(request.channels()).stream().map(Enum::name).toList()));
        return response(notification, institutionId);
    }

    @Transactional
    public void queueStudentSponsorConsentRequest(UUID institutionId, UUID studentAccountId,
                                                   UUID studentId, String studentName) {
        if (studentAccountId == null) return;
        String subject = "Sponsor consent request";
        String body = "A sponsor has requested access to your academic and finance information"
            + " for " + studentName + ". Review and respond to the request in your student workspace.";
        Notification notification = new Notification(studentAccountId, null, null,
            subject, body, NotificationCategory.FINANCE, null, null, actorId());
        notification.setScheduledAt(Instant.now());
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        var account = accounts.findByIdAndInstitutionId(studentAccountId, institutionId).orElse(null);
        if (account == null || !account.isActive() || !account.isEmailVerified()) return;
        NotificationDelivery delivery = new NotificationDelivery(notification.getId(),
            NotificationChannel.EMAIL, account.getEmail());
        delivery.assignInstitutionId(institutionId);
        deliveries.save(delivery);
        notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(
            institutionId, notification.getId()));
    }

    @Transactional
    public void queueScheduledFinanceReminder(UUID institutionId, UUID recipientAccountId,
                                               String recipientEmail, String recipientPhone,
                                               String subject, String body) {
        if (recipientAccountId != null
            && accounts.findByIdAndInstitutionId(recipientAccountId, institutionId).isEmpty()) return;
        List<NotificationChannel> channels = new ArrayList<>();
        if (recipientEmail != null && !recipientEmail.isBlank()
            && channelEnabled(recipientAccountId, NotificationCategory.FINANCE,
                NotificationChannel.EMAIL, institutionId)) {
            channels.add(NotificationChannel.EMAIL);
        }
        if (recipientPhone != null && !recipientPhone.isBlank()
            && channelEnabled(recipientAccountId, NotificationCategory.FINANCE,
                NotificationChannel.SMS, institutionId)) {
            channels.add(NotificationChannel.SMS);
        }
        Notification notification = new Notification(recipientAccountId, recipientEmail, recipientPhone,
            requiredText(subject, "Reminder subject is required"),
            requiredText(body, "Reminder body is required"),
            NotificationCategory.FINANCE, null, null, null);
        notification.setScheduledAt(Instant.now());
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        for (NotificationChannel channel : channels) {
            String address = channel == NotificationChannel.EMAIL ? recipientEmail : recipientPhone;
            NotificationDelivery delivery = new NotificationDelivery(notification.getId(), channel, address);
            delivery.assignInstitutionId(institutionId);
            delivery.scheduleFor(Instant.now());
            deliveries.save(delivery);
        }
        notification.updateDeliveryState(
            deliveries.findAllByInstitutionIdAndNotificationId(institutionId, notification.getId()));
    }

    @Transactional
    public int queueCampaign(UUID campaignId, UUID institutionId, UUID templateId, NotificationCategory category,
                             String subjectTemplate, String bodyTemplate, List<String> allowedVariables,
                             Map<String, String> variables, UUID createdBy, Instant queuedAt,
                             List<UserAccount> recipients) {
        validateCampaignContent(subjectTemplate, bodyTemplate, allowedVariables, variables);
        Map<String, String> supplied = variables == null ? Map.of() : variables;
        int queued = 0;
        for (UserAccount account : recipients) {
            if (!account.isActive() || !institutionId.equals(account.getInstitutionId())
                || !channelEnabled(account.getId(), category, NotificationChannel.EMAIL, institutionId)) {
                continue;
            }
            String subject = render(subjectTemplate, subjectTemplate, bodyTemplate, allowedVariables, account, supplied);
            String body = render(bodyTemplate, subjectTemplate, bodyTemplate, allowedVariables, account, supplied);
            validateRenderedContent(subject, body);
            Notification notification = new Notification(account.getId(), account.getEmail(), null, subject, body,
                category, templateId, null, createdBy);
            notification.setCampaignId(campaignId);
            notification.setScheduledAt(queuedAt);
            notification.assignInstitutionId(institutionId);
            notifications.save(notification);
            createDelivery(notification, institutionId, NotificationChannel.EMAIL, account.getEmail(), queuedAt);
            notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(
                institutionId, notification.getId()));
            queued++;
        }
        return queued;
    }

    @Transactional
    public void queueLibraryEmail(UUID institutionId, UUID recipientUserId, String email,
                                  String subject, String body) {
        if (email == null || email.isBlank()) return;
        validateRenderedContent(subject, body);
        Instant now = Instant.now();
        Notification notification = new Notification(recipientUserId, email, null, subject, body,
            NotificationCategory.LIBRARY, null, null, null);
        notification.setScheduledAt(now);
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        createDelivery(notification, institutionId, NotificationChannel.EMAIL, email, now);
    }

    @Transactional
    public void queueSystemEmail(UUID institutionId, UUID recipientUserId, String email,
                                 String subject, String body) {
        if (email == null || email.isBlank()) return;
        validateRenderedContent(subject, body);
        Instant now = Instant.now();
        Notification notification = new Notification(recipientUserId, email, null, subject, body,
            NotificationCategory.GENERAL, null, null, null);
        notification.setScheduledAt(now);
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        createDelivery(notification, institutionId, NotificationChannel.EMAIL, email, now);
    }

    @Transactional
    public void queueSystemSms(UUID institutionId, String phone, String body) {
        String normalizedPhone = normalizePhone(phone);
        if (normalizedPhone == null || !normalizedPhone.matches("^\\+[1-9][0-9]{7,14}$")) {
            throw new IllegalArgumentException("SMS phone numbers must use international E.164 format");
        }
        validateRenderedContent("Applicant portal verification", body);
        Instant now = Instant.now();
        Notification notification = new Notification(null, null, normalizedPhone,
            "Applicant portal verification", body, NotificationCategory.GENERAL, null, null, null);
        notification.setScheduledAt(now);
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        createDelivery(notification, institutionId, NotificationChannel.SMS, normalizedPhone, now);
        notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(
            institutionId, notification.getId()));
        audit.record(null, "QUEUE", "NOTIFICATION", notification.getId().toString(),
            "Applicant verification SMS queued");
    }

    @Transactional
    public void queueAdmissionSubmissionAcknowledgement(UUID institutionId, String email, String phone,
                                                        String subject, String body) {
        String normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        String normalizedPhone = normalizePhone(phone);
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException("An email recipient is required for admission confirmation");
        }
        if (normalizedPhone == null || !normalizedPhone.matches("^\\+[1-9][0-9]{7,14}$")) {
            throw new IllegalArgumentException("Admission confirmation phone numbers must use international E.164 format");
        }
        validateRenderedContent(subject, body);

        Instant now = Instant.now();
        Notification notification = new Notification(null, normalizedEmail, normalizedPhone, subject, body,
            NotificationCategory.GENERAL, null, null, null);
        notification.setScheduledAt(now);
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        createDelivery(notification, institutionId, NotificationChannel.EMAIL, normalizedEmail, now);
        createDelivery(notification, institutionId, NotificationChannel.SMS, normalizedPhone, now);
        notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(
            institutionId, notification.getId()));
        audit.record(null, "QUEUE", "NOTIFICATION", notification.getId().toString(),
            "Admission confirmation queued with EMAIL and SMS");
    }

    public void validateCampaignContent(String subjectTemplate, String bodyTemplate, List<String> allowedVariables,
                                        Map<String, String> variables) {
        validateTemplate(subjectTemplate, bodyTemplate, allowedVariables);
        Map<String, String> supplied = variables == null ? Map.of() : variables;
        if (!allowedVariables.containsAll(supplied.keySet())) {
            throw new IllegalArgumentException("Campaign received variables that are not declared");
        }
        if (supplied.keySet().stream().anyMatch(Set.of("firstName", "lastName", "email")::contains)) {
            throw new IllegalArgumentException("Account template variables are populated automatically");
        }
        if (supplied.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Campaign variable values cannot be null");
        }
        Set<String> referenced = new java.util.HashSet<>();
        collectVariables(subjectTemplate, referenced);
        collectVariables(bodyTemplate, referenced);
        Set<String> missing = new java.util.HashSet<>(referenced);
        missing.removeAll(supplied.keySet());
        missing.removeAll(Set.of("firstName", "lastName", "email"));
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Every non-account template variable must have a value");
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.Response> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return notifications.findTop200ByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(row -> response(row, institutionId)).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.Response> inbox() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return notifications.findInboxForRecipient(institutionId, actorId(), Instant.now(), PageRequest.of(0, 100))
            .getContent().stream()
            .map(row -> response(row, institutionId)).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return notifications.countUnreadForRecipient(institutionId, actorId(), Instant.now());
    }

    @Transactional
    public NotificationDtos.Response markRead(UUID id, boolean read) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID recipientId = actorId();
        Notification notification = notifications.findByIdAndInstitutionIdAndRecipientUserId(
                id, institutionId, recipientId)
            .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (read) notification.markRead(); else notification.markUnread();
        audit.record(recipientId, read ? "READ" : "MARK_UNREAD", "NOTIFICATION", id.toString(),
            read ? "Recipient opened notification" : "Recipient marked notification unread");
        return response(notification, institutionId);
    }

    @Transactional
    public NotificationDtos.Response retry(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Notification notification = notifications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        List<NotificationDelivery> rows = deliveries.findAllByInstitutionIdAndNotificationId(institutionId, id);
        List<NotificationDelivery> failed = rows.stream()
            .filter(row -> row.getStatus() == NotificationChannelStatus.FAILED
                || row.getStatus() == NotificationChannelStatus.DEAD_LETTER).toList();
        if (failed.isEmpty()) throw new IllegalArgumentException("Notification has no failed channels to retry");
        for (NotificationDelivery delivery : failed) delivery.retry();
        notification.updateDeliveryState(rows);
        audit.record(actorId(), "RETRY", "NOTIFICATION", id.toString(),
            "Failed notification channels requeued: " + failed.size());
        return response(notification, institutionId);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.DeliveryResponse> deadLetters() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return deliveries.findAllByInstitutionIdAndStatusOrderByCreatedAtDesc(
            institutionId, NotificationChannelStatus.DEAD_LETTER).stream()
            .map(this::deliveryResponse).toList();
    }

    @Transactional(readOnly = true)
    public NotificationDtos.DeliveryHistoryResponse history(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Notification notification = notifications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        List<NotificationDtos.DeliveryResponse> deliveryRows = deliveries
            .findAllByInstitutionIdAndNotificationIdOrderByChannelAsc(institutionId, id).stream()
            .map(this::deliveryResponse).toList();
        List<AuditEvent> eventRows = auditEvents
            .findAllByInstitutionIdAndResourceAndResourceIdOrderByOccurredAtDesc(
                institutionId, "NOTIFICATION", id.toString());
        List<UUID> actorIds = eventRows.stream()
            .map(AuditEvent::getActorUserId)
            .filter(actorId -> actorId != null)
            .distinct()
            .toList();
        Map<UUID, String> actorNames = actorIds.isEmpty()
            ? Map.of()
            : accounts.findAllByInstitutionIdAndIdIn(institutionId, actorIds).stream()
                .collect(java.util.stream.Collectors.toMap(UserAccount::getId,
                    user -> (user.getFirstName() + " " + user.getLastName()).trim()));
        List<NotificationDtos.AuditEventResponse> auditRows = eventRows.stream()
            .map(event -> new NotificationDtos.AuditEventResponse(event.getId(), event.getActorUserId(),
                event.getActorUserId() == null ? "System or external actor"
                    : actorNames.getOrDefault(event.getActorUserId(), "Unknown user"),
                event.getAction(), event.getDetails(), event.getOccurredAt())).toList();
        return new NotificationDtos.DeliveryHistoryResponse(response(notification, institutionId), deliveryRows, auditRows);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.ScheduleResponse> schedules() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return schedules.findAllByInstitutionIdOrderByNextRunAtAsc(institutionId).stream()
            .map(this::scheduleResponse).toList();
    }

    @Transactional
    public NotificationDtos.ScheduleResponse createSchedule(NotificationDtos.ScheduleRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!request.emailEnabled() && !request.smsEnabled()) {
            throw new IllegalArgumentException("Select at least one delivery channel");
        }
        List<NotificationChannel> channels = new ArrayList<>();
        if (request.emailEnabled()) channels.add(NotificationChannel.EMAIL);
        if (request.smsEnabled()) channels.add(NotificationChannel.SMS);
        ResolvedRecipient recipient = resolveRecipient(request.recipient(), request.phone(), channels, institutionId);
        NotificationTemplate template = activeTemplate(request.templateId(), institutionId);
        validateTemplateVariables(template, request.variables(), recipient.account());
        validatePreferences(recipient.accountId(), template.getCategory(), channels, institutionId);
        if (request.frequency() != NotificationScheduleFrequency.ONCE
            && request.endsAt() != null && !request.endsAt().isAfter(request.startsAt())) {
            throw new IllegalArgumentException("Recurring schedules must end after their start time");
        }
        NotificationSchedule schedule = new NotificationSchedule(template.getId(), recipient.accountId(),
            recipient.email(), recipient.phone(), request.emailEnabled(), request.smsEnabled(),
            writeVariables(request.variables()), request.startsAt(), request.frequency(), request.endsAt(), actorId());
        schedule.assignInstitutionId(institutionId);
        schedules.save(schedule);
        audit.record(actorId(), "CREATE", "NOTIFICATION_SCHEDULE", schedule.getId().toString(),
            "Notification schedule created with frequency " + request.frequency());
        return scheduleResponse(schedule);
    }

    @Transactional
    public NotificationDtos.ScheduleResponse cancelSchedule(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        NotificationSchedule schedule = schedules.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification schedule not found"));
        if (!schedule.isActive()) throw new IllegalArgumentException("Notification schedule is already inactive");
        schedule.cancel();
        audit.record(actorId(), "CANCEL", "NOTIFICATION_SCHEDULE", id.toString(),
            "Notification schedule cancelled");
        return scheduleResponse(schedule);
    }

    @Transactional
    public List<UUID> claimDueDeliveries(Instant now) {
        List<NotificationDelivery> due = deliveries.lockDueDeliveries(
            NotificationChannelStatus.QUEUE, now, PageRequest.of(0, 50));
        for (NotificationDelivery delivery : due) {
            delivery.beginAttempt();
            UUID institutionId = delivery.getInstitutionId();
            notifications.findByIdAndInstitutionId(delivery.getNotificationId(), institutionId)
                .ifPresent(notification -> notification.updateDeliveryState(
                    deliveries.findAllByInstitutionIdAndNotificationId(institutionId, notification.getId())));
        }
        return due.stream().map(NotificationDelivery::getId).toList();
    }

    @Transactional
    public void recoverExpiredDeliveries(Instant now) {
        List<NotificationDelivery> expired = deliveries.lockExpiredAttempts(
            NotificationChannelStatus.PROCESSING, now, PageRequest.of(0, 50));
        for (NotificationDelivery delivery : expired) {
            delivery.markFailed("Delivery worker did not complete before its processing lease expired",
                delivery.getAttemptCount() < MAX_ATTEMPTS);
            updateAggregate(delivery);
            audit.recordForInstitution(delivery.getInstitutionId(), null, "DELIVERY_WORKER_RECOVERED",
                "NOTIFICATION", delivery.getNotificationId().toString(),
                delivery.getChannel() + " delivery attempt recovered after worker interruption");
        }
    }

    @Transactional(readOnly = true)
    public DeliveryWork deliveryWork(UUID deliveryId) {
        NotificationDelivery delivery = deliveries.findById(deliveryId)
            .orElseThrow(() -> new IllegalArgumentException("Notification delivery not found"));
        Notification notification = notifications.findByIdAndInstitutionId(
                delivery.getNotificationId(), delivery.getInstitutionId())
            .orElseThrow(() -> new IllegalStateException("Notification delivery references a missing notification"));
        return new DeliveryWork(delivery.getId(), delivery.getInstitutionId(), delivery.getNotificationId(),
            delivery.getChannel(), delivery.getRecipientAddress(), notification.getSubject(), notification.getBody(),
            notification.getCategory(), notification.getRecipientUserId(),
            channelEnabled(notification.getRecipientUserId(), notification.getCategory(), delivery.getChannel(),
                delivery.getInstitutionId()));
    }

    @Transactional
    public void finishDelivery(UUID deliveryId, String providerMessageId) {
        NotificationDelivery delivery = deliveries.findByIdAndInstitutionIdForUpdate(
                deliveryId, deliveries.findById(deliveryId).orElseThrow().getInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Notification delivery not found"));
        delivery.markSent(providerMessageId);
        updateAggregate(delivery);
        audit.recordForInstitution(delivery.getInstitutionId(), null, "SENT_" + delivery.getChannel(),
            "NOTIFICATION", delivery.getNotificationId().toString(),
            delivery.getChannel() + " provider accepted the message");
    }

    @Transactional
    public void failDelivery(UUID deliveryId, String message, boolean retryable) {
        NotificationDelivery existing = deliveries.findById(deliveryId)
            .orElseThrow(() -> new IllegalArgumentException("Notification delivery not found"));
        NotificationDelivery delivery = deliveries.findByIdAndInstitutionIdForUpdate(
                deliveryId, existing.getInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Notification delivery not found"));
        delivery.markFailed(sanitizeError(message), retryable && delivery.getAttemptCount() < MAX_ATTEMPTS);
        updateAggregate(delivery);
        audit.recordForInstitution(delivery.getInstitutionId(), null,
            delivery.getStatus() == NotificationChannelStatus.QUEUE ? "RETRY_SCHEDULED" : "FAILED_" + delivery.getChannel(),
            "NOTIFICATION", delivery.getNotificationId().toString(),
            delivery.getChannel() + " delivery attempt " + delivery.getAttemptCount() + " failed");
    }

    @Transactional
    public void recordSmsDeliveryReport(String providerMessageId, String providerStatus, String failureReason) {
        NotificationDelivery delivery = deliveries.findFirstByProviderMessageId(providerMessageId)
            .orElseThrow(() -> new IllegalArgumentException("SMS delivery reference was not found"));
        UUID institutionId = delivery.getInstitutionId();
        if (delivery.getChannel() != NotificationChannel.SMS) {
            throw new IllegalArgumentException("Delivery reference is not an SMS message");
        }
        if (delivery.getStatus() != NotificationChannelStatus.SENT) return;
        String normalized = providerStatus.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("success") || normalized.equals("delivered")) {
            delivery.markDelivered();
        } else {
            delivery.markFailed(sanitizeError(failureReason == null || failureReason.isBlank()
                ? "SMS delivery failed at the provider" : failureReason), false);
        }
        updateAggregate(delivery);
        audit.recordForInstitution(institutionId, null,
            delivery.getStatus() == NotificationChannelStatus.DELIVERED ? "DELIVERED_SMS" : "FAILED_SMS",
            "NOTIFICATION", delivery.getNotificationId().toString(),
            "Africa's Talking delivery report: " + delivery.getStatus());
    }

    @Transactional
    public void processDueSchedules(Instant now) {
        List<NotificationSchedule> dueSchedules = schedules.lockDueSchedules(now, PageRequest.of(0, 50));
        for (NotificationSchedule schedule : dueSchedules) {
            UUID institutionId = schedule.getInstitutionId();
            NotificationTemplate template = templates.findByIdAndInstitutionId(schedule.getTemplateId(), institutionId)
                .filter(NotificationTemplate::isActive)
                .orElse(null);
            if (template == null) {
                schedule.cancel();
                audit.recordForInstitution(institutionId, schedule.getCreatedBy(), "CANCEL",
                    "NOTIFICATION_SCHEDULE", schedule.getId().toString(),
                    "Schedule disabled because its template is unavailable or archived");
                continue;
            }
            Map<String, String> variables = readVariables(schedule.getVariablesJson());
            UserAccount account = schedule.getRecipientUserId() == null ? null
                : accounts.findByIdAndInstitutionId(schedule.getRecipientUserId(), institutionId).orElse(null);
            if (schedule.getRecipientUserId() != null && (account == null || !account.isActive())) {
                schedule.cancel();
                audit.recordForInstitution(institutionId, schedule.getCreatedBy(), "CANCEL",
                    "NOTIFICATION_SCHEDULE", schedule.getId().toString(),
                    "Schedule disabled because its recipient account is unavailable");
                continue;
            }
            String subject;
            String body;
            try {
                subject = render(template.getSubjectTemplate(), template, account, variables);
                body = render(template.getBodyTemplate(), template, account, variables);
                validateRenderedContent(subject, body);
            } catch (IllegalArgumentException exception) {
                schedule.cancel();
                audit.recordForInstitution(institutionId, schedule.getCreatedBy(), "CANCEL",
                    "NOTIFICATION_SCHEDULE", schedule.getId().toString(),
                    "Schedule disabled because its content could not be rendered: " + sanitizeError(exception.getMessage()));
                continue;
            }
            Notification notification = new Notification(schedule.getRecipientUserId(), schedule.getRecipientEmail(),
                schedule.getRecipientPhone(), subject, body, template.getCategory(), template.getId(), schedule.getId(),
                schedule.getCreatedBy());
            notification.setScheduledAt(now);
            notification.assignInstitutionId(institutionId);
            notifications.save(notification);
            if (schedule.isEmailEnabled()) createDelivery(notification, institutionId, NotificationChannel.EMAIL, schedule.getRecipientEmail(), now);
            if (schedule.isSmsEnabled()) createDelivery(notification, institutionId, NotificationChannel.SMS, schedule.getRecipientPhone(), now);
            notification.updateDeliveryState(deliveries.findAllByInstitutionIdAndNotificationId(institutionId, notification.getId()));
            schedule.advance(now);
            audit.recordForInstitution(institutionId, schedule.getCreatedBy(), "QUEUE",
                "NOTIFICATION", notification.getId().toString(),
                "Recurring schedule dispatched one notification instance");
        }
    }

    private NotificationDtos.Response response(Notification notification, UUID institutionId) {
        List<NotificationDtos.DeliveryResponse> deliveryRows = deliveries
            .findAllByInstitutionIdAndNotificationIdOrderByChannelAsc(institutionId, notification.getId()).stream()
            .map(this::deliveryResponse).toList();
        return new NotificationDtos.Response(notification.getId(), notification.getRecipientUserId(),
            notification.getRecipient(), notification.getRecipientPhone(), notification.getSubject(),
            notification.getBody(), notification.getCategory(), notification.getStatus(),
            notification.getAttemptCount(), notification.getLastError(), notification.getNextAttemptAt(),
            notification.getSentAt(), notification.getCreatedAt(), notification.getReadAt(),
            notification.getScheduledAt(), deliveryRows);
    }

    private NotificationDtos.DeliveryResponse deliveryResponse(NotificationDelivery delivery) {
        return new NotificationDtos.DeliveryResponse(delivery.getId(), delivery.getChannel(),
            delivery.getRecipientAddress(), delivery.getStatus(), delivery.getAttemptCount(),
            delivery.getLastError(), delivery.getNextAttemptAt(), delivery.getSentAt(),
            delivery.getDeliveredAt(), delivery.getProviderMessageId(), delivery.getCreatedAt());
    }

    private NotificationDtos.TemplateResponse templateResponse(NotificationTemplate template) {
        return new NotificationDtos.TemplateResponse(template.getId(), template.getTemplateKey(),
            template.getName(), template.getCategory(), template.getSubjectTemplate(), template.getBodyTemplate(),
            template.getAllowedVariables(), template.isActive(), template.getVersion(),
            template.getCreatedAt(), template.getUpdatedAt());
    }

    private NotificationDtos.ScheduleResponse scheduleResponse(NotificationSchedule schedule) {
        return new NotificationDtos.ScheduleResponse(schedule.getId(), schedule.getTemplateId(),
            schedule.getRecipientEmail(), schedule.getRecipientPhone(), schedule.isEmailEnabled(),
            schedule.isSmsEnabled(), schedule.getNextRunAt(), schedule.getFrequency(), schedule.getEndsAt(),
            schedule.isActive(), schedule.getLastRunAt(), schedule.getCreatedAt());
    }

    private ResolvedRecipient resolveRecipient(String email, String phone, List<NotificationChannel> channels,
                                               UUID institutionId) {
        String normalizedEmail = email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
        String normalizedPhone = normalizePhone(phone);
        Set<NotificationChannel> selected = distinctChannels(channels);
        if (selected.contains(NotificationChannel.EMAIL) && normalizedEmail == null) {
            throw new IllegalArgumentException("An email recipient is required for email delivery");
        }
        if (selected.contains(NotificationChannel.SMS) && normalizedPhone == null) {
            throw new IllegalArgumentException("A phone number is required for SMS delivery");
        }
        if (normalizedPhone != null && !normalizedPhone.matches("^\\+[1-9][0-9]{7,14}$")) {
            throw new IllegalArgumentException("SMS phone numbers must use international E.164 format");
        }
        UserAccount account = normalizedEmail == null ? null
            : accounts.findByEmailIgnoreCaseAndInstitutionId(normalizedEmail, institutionId).orElse(null);
        if (account != null && !account.isActive()) {
            throw new IllegalArgumentException("Recipient account is not active");
        }
        if (account != null) normalizedEmail = account.getEmail();
        return new ResolvedRecipient(account == null ? null : account.getId(), normalizedEmail,
            normalizedPhone, account);
    }

    private void validatePreferences(UUID accountId, NotificationCategory category,
                                     List<NotificationChannel> channels, UUID institutionId) {
        if (accountId == null) return;
        for (NotificationChannel channel : distinctChannels(channels)) {
            if (!channelEnabled(accountId, category, channel, institutionId)) {
                throw new IllegalArgumentException("Recipient has disabled " + channel + " notifications for " + category);
            }
        }
    }

    private boolean channelEnabled(UUID accountId, NotificationCategory category,
                                   NotificationChannel channel, UUID institutionId) {
        if (accountId == null) return true;
        UserAccount account = accounts.findByIdAndInstitutionId(accountId, institutionId).orElse(null);
        if (account == null || !account.isActive()) return false;
        NotificationPreference preference = preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId)
            .orElse(null);
        NotificationCategoryPreference categoryPreference = categoryPreferences
            .findByInstitutionIdAndRecipientUserIdAndCategory(institutionId, accountId, category).orElse(null);
        return channel == NotificationChannel.EMAIL
            ? (preference == null || preference.isEmailEnabled())
                && (categoryPreference == null || categoryPreference.isEmailEnabled())
            : preference != null && preference.isSmsEnabled()
                && (categoryPreference == null || categoryPreference.isSmsEnabled());
    }

    private NotificationTemplate activeTemplate(UUID id, UUID institutionId) {
        return templates.findByIdAndInstitutionId(id, institutionId)
            .filter(NotificationTemplate::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active notification template not found"));
    }

    private void validateTemplate(String subject, String body, List<String> allowedVariables) {
        Set<String> allowed = Set.copyOf(allowedVariables);
        Set<String> referenced = new java.util.HashSet<>();
        collectVariables(subject, referenced);
        collectVariables(body, referenced);
        if (!allowed.containsAll(referenced)) {
            throw new IllegalArgumentException("Template uses variables not listed in allowed variables");
        }
        if (allowed.size() != allowedVariables.size()) {
            throw new IllegalArgumentException("Template variable names must be unique");
        }
    }

    private void validateTemplateVariables(NotificationTemplate template, Map<String, String> values,
                                           UserAccount account) {
        Map<String, String> supplied = values == null ? Map.of() : values;
        if (!template.getAllowedVariables().containsAll(supplied.keySet())) {
            throw new IllegalArgumentException("Template received variables that are not declared");
        }
        if (supplied.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Template variable values cannot be null");
        }
        Set<String> referenced = new java.util.HashSet<>();
        collectVariables(template.getSubjectTemplate(), referenced);
        collectVariables(template.getBodyTemplate(), referenced);
        Set<String> missing = new java.util.HashSet<>(referenced);
        missing.removeAll(supplied.keySet());
        if (account != null) missing.removeAll(Set.of("firstName", "lastName", "email"));
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Every variable used by the template must have a value");
        }
    }

    private String render(String text, NotificationTemplate template, UserAccount account, Map<String, String> values) {
        validateTemplateVariables(template, values, account);
        return renderText(text, account, values);
    }

    private String render(String text, String subjectTemplate, String bodyTemplate, List<String> allowedVariables,
                          UserAccount account, Map<String, String> values) {
        validateCampaignContent(subjectTemplate, bodyTemplate, allowedVariables, values);
        return renderText(text, account, values);
    }

    private String renderText(String text, UserAccount account, Map<String, String> values) {
        Map<String, String> context = new LinkedHashMap<>();
        if (account != null) {
            context.put("firstName", account.getFirstName());
            context.put("lastName", account.getLastName());
            context.put("email", account.getEmail());
        }
        if (values != null) {
            values.forEach((key, value) -> {
                if (context.containsKey(key)) {
                    throw new IllegalArgumentException("Account variables cannot be overridden");
                }
                context.put(key, value);
            });
        }
        Matcher matcher = VARIABLE.matcher(text);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String value = context.get(matcher.group(1));
            if (value == null) throw new IllegalArgumentException("Missing value for template variable: " + matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public String validateCampaignRecipients(UUID institutionId, NotificationCategory category,
                                             String subjectTemplate, String bodyTemplate,
                                             List<String> allowedVariables, Map<String, String> variables,
                                             List<UserAccount> recipients) {
        validateCampaignContent(subjectTemplate, bodyTemplate, allowedVariables, variables);
        for (UserAccount account : recipients) {
            if (!account.isActive() || !institutionId.equals(account.getInstitutionId())
                || !channelEnabled(account.getId(), category, NotificationChannel.EMAIL, institutionId)) {
                continue;
            }
            try {
                validateRenderedContent(
                    render(subjectTemplate, subjectTemplate, bodyTemplate, allowedVariables, account, variables),
                    render(bodyTemplate, subjectTemplate, bodyTemplate, allowedVariables, account, variables));
            } catch (IllegalArgumentException exception) {
                return exception.getMessage();
            }
        }
        return null;
    }

    private void collectVariables(String template, Set<String> result) {
        Matcher matcher = VARIABLE.matcher(template);
        while (matcher.find()) result.add(matcher.group(1));
        String withoutVariables = VARIABLE.matcher(template).replaceAll("");
        if (withoutVariables.contains("{{") || withoutVariables.contains("}}")) {
            throw new IllegalArgumentException("Template contains an invalid variable expression");
        }
    }

    private Set<NotificationChannel> distinctChannels(List<NotificationChannel> channels) {
        if (channels == null || channels.isEmpty()) throw new IllegalArgumentException("Select at least one delivery channel");
        EnumSet<NotificationChannel> result = EnumSet.copyOf(channels);
        if (result.size() != channels.size()) throw new IllegalArgumentException("Delivery channels must be unique");
        return result;
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        return phone.replaceAll("[ ()-]", "");
    }

    private String requiredText(String value, String error) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(error);
        return value.trim();
    }

    private void validateRenderedContent(String subject, String body) {
        if (subject == null || subject.isBlank() || subject.length() > 150
            || subject.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Rendered notification subject must be 1-150 printable characters");
        }
        if (body == null || body.isBlank() || body.length() > 4000) {
            throw new IllegalArgumentException("Rendered notification body must be 1-4000 characters");
        }
    }

    private void createDelivery(Notification notification, UUID institutionId, NotificationChannel channel,
                                String recipient, Instant scheduledAt) {
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalStateException("Scheduled notification has no recipient for " + channel);
        }
        NotificationDelivery delivery = new NotificationDelivery(notification.getId(), channel, recipient);
        delivery.assignInstitutionId(institutionId);
        delivery.scheduleFor(scheduledAt);
        deliveries.save(delivery);
    }

    private void updateAggregate(NotificationDelivery delivery) {
        UUID institutionId = delivery.getInstitutionId();
        notifications.findByIdAndInstitutionId(delivery.getNotificationId(), institutionId)
            .ifPresent(notification -> notification.updateDeliveryState(
                deliveries.findAllByInstitutionIdAndNotificationId(institutionId, notification.getId())));
    }

    private Map<String, String> readVariables(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored notification variables are invalid", exception);
        }
    }

    private String writeVariables(Map<String, String> variables) {
        try {
            String json = objectMapper.writeValueAsString(variables == null ? Map.of() : variables);
            if (json.length() > 4000) {
                throw new IllegalArgumentException("Notification variables exceed the storage limit");
            }
            return json;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Notification variables could not be stored", exception);
        }
    }

    private String sanitizeError(String message) {
        if (message == null || message.isBlank()) return "Provider rejected the notification";
        String sanitized = message.replaceAll("[\\r\\n\\t]", " ").trim();
        return sanitized.length() > 1000 ? sanitized.substring(0, 1000) : sanitized;
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated notification actor is required");
    }

    public record DeliveryWork(UUID deliveryId, UUID institutionId, UUID notificationId,
                               NotificationChannel channel, String recipientAddress,
                               String subject, String body, NotificationCategory category, UUID recipientUserId,
                               boolean preferencesEnabled) {}
    private record ResolvedRecipient(UUID accountId, String email, String phone, UserAccount account) {}
}
