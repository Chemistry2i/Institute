package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationPreferenceDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.domain.NotificationCategory;
import com.server.TIMS.notifications.domain.NotificationCategoryPreference;
import com.server.TIMS.notifications.repository.NotificationCategoryPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationPreferenceService {
    private final NotificationPreferenceRepository preferences;
    private final NotificationCategoryPreferenceRepository categoryPreferences;
    private final UserAccountRepository accounts;
    private final AuditService audit;

    public NotificationPreferenceService(NotificationPreferenceRepository preferences,
                                         NotificationCategoryPreferenceRepository categoryPreferences,
                                         UserAccountRepository accounts,
                                         AuditService audit) {
        this.preferences = preferences;
        this.categoryPreferences = categoryPreferences;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public NotificationPreferenceDtos.Response current() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = actorId();
        accounts.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account is not available"));
        NotificationPreference preference = preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId)
            .orElse(null);
        return response(accountId, preference,
            categoryPreferences.findAllByInstitutionIdAndRecipientUserIdOrderByCategoryAsc(institutionId, accountId));
    }

    @Transactional
    public NotificationPreferenceDtos.Response update(NotificationPreferenceDtos.UpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = actorId();
        UserAccount account = accounts.findByIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account is not available"));
        NotificationPreference preference = preferences.findByInstitutionIdAndRecipientUserId(
                institutionId, account.getId())
            .orElseGet(() -> {
                NotificationPreference created = new NotificationPreference(account.getId());
                created.assignInstitutionId(institutionId);
                return created;
            });
        if (request.emailEnabled() != null) preference.setEmailEnabled(request.emailEnabled());
        if (request.smsEnabled() != null) preference.setSmsEnabled(request.smsEnabled());
        preferences.save(preference);
        if (request.categories() != null) {
            Map<NotificationCategory, Boolean> seen = new EnumMap<>(NotificationCategory.class);
            for (NotificationPreferenceDtos.CategoryUpdate update : request.categories()) {
                if (seen.put(update.category(), Boolean.TRUE) != null) {
                    throw new IllegalArgumentException("Each notification category can only be updated once");
                }
                NotificationCategoryPreference categoryPreference =
                    categoryPreferences.findByInstitutionIdAndRecipientUserIdAndCategory(
                        institutionId, account.getId(), update.category())
                    .orElseGet(() -> {
                        NotificationCategoryPreference created = new NotificationCategoryPreference(
                            account.getId(), update.category(), true, true);
                        created.assignInstitutionId(institutionId);
                        return created;
                    });
                categoryPreference.update(update.emailEnabled(), update.smsEnabled());
                categoryPreferences.save(categoryPreference);
            }
        }
        audit.record(account.getId(), "UPDATE", "NOTIFICATION_PREFERENCES", account.getId().toString(),
            "Notification channel and category preferences updated");
        return response(account.getId(), preference,
            categoryPreferences.findAllByInstitutionIdAndRecipientUserIdOrderByCategoryAsc(institutionId, account.getId()));
    }

    private NotificationPreferenceDtos.Response response(UUID accountId, NotificationPreference preference,
                                                          List<NotificationCategoryPreference> categories) {
        List<NotificationPreferenceDtos.CategoryResponse> categoryResponses = List.of(NotificationCategory.values())
            .stream()
            .map(category -> categories.stream()
                .filter(row -> row.getCategory() == category)
                .findFirst()
                .map(row -> new NotificationPreferenceDtos.CategoryResponse(
                    category, row.isEmailEnabled(), row.isSmsEnabled()))
                .orElseGet(() -> new NotificationPreferenceDtos.CategoryResponse(category, true, true)))
            .toList();
        return new NotificationPreferenceDtos.Response(accountId,
            preference == null || preference.isEmailEnabled(),
            preference != null && preference.isSmsEnabled(),
            categoryResponses, preference == null ? null : preference.getUpdatedAt());
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            if (!user.getInstitutionId().equals(TenantContext.requireInstitutionId())) {
                throw new IllegalStateException("Authenticated user does not belong to the current institution");
            }
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated account is required for notification preferences");
    }
}
