package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationPreferenceDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class NotificationPreferenceService {
    private final NotificationPreferenceRepository preferences;
    private final UserAccountRepository accounts;
    private final CurrentStudentProvider currentStudent;
    private final AuditService audit;

    public NotificationPreferenceService(NotificationPreferenceRepository preferences,
                                         UserAccountRepository accounts,
                                         CurrentStudentProvider currentStudent,
                                         AuditService audit) {
        this.preferences = preferences;
        this.accounts = accounts;
        this.currentStudent = currentStudent;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public NotificationPreferenceDtos.Response current() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = currentStudent.currentStudent().getAccountId();
        return preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId)
            .map(this::response)
            .orElseGet(() -> new NotificationPreferenceDtos.Response(accountId, true, null));
    }

    @Transactional
    public NotificationPreferenceDtos.Response update(NotificationPreferenceDtos.UpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        UUID accountId = student.getAccountId();
        UserAccount account = accounts.findByIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account is not available"));
        NotificationPreference preference = preferences.findByInstitutionIdAndRecipientUserId(
                institutionId, account.getId())
            .orElseGet(() -> {
                NotificationPreference created = new NotificationPreference(account.getId());
                created.assignInstitutionId(institutionId);
                return created;
            });
        preference.setEmailEnabled(request.emailEnabled());
        preferences.save(preference);
        audit.record(account.getId(), "UPDATE", "NOTIFICATION_PREFERENCES", account.getId().toString(),
            "Email notification preference updated");
        return response(preference);
    }

    private NotificationPreferenceDtos.Response response(NotificationPreference preference) {
        return new NotificationPreferenceDtos.Response(preference.getRecipientUserId(),
            preference.isEmailEnabled(), preference.getUpdatedAt());
    }
}
