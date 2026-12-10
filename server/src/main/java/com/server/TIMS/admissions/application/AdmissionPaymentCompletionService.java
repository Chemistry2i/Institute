package com.server.TIMS.admissions.application;

import com.server.TIMS.admissions.api.AdmissionsDtos;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttempt;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttemptStatus;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.admissions.repository.AdmissionPaymentAttemptRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdmissionPaymentCompletionService {
    private final AdmissionPaymentAttemptRepository attempts;
    private final AdmissionApplicationRepository applications;
    private final AdmissionsService admissions;
    private final AuditService audit;
    private final NotificationService notifications;

    public AdmissionPaymentCompletionService(AdmissionPaymentAttemptRepository attempts,
                                             AdmissionApplicationRepository applications,
                                             AdmissionsService admissions, AuditService audit,
                                             NotificationService notifications) {
        this.attempts = attempts;
        this.applications = applications;
        this.admissions = admissions;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional
    public void complete(UUID institutionId, FlutterwaveClient.VerifiedTransaction transaction) {
        UUID previousInstitutionId = TenantContext.currentInstitutionId().orElse(null);
        TenantContext.setInstitutionId(institutionId);
        try {
            AdmissionPaymentAttempt initialAttempt = attempts.findByInstitutionIdAndPaymentReference(
                    institutionId, transaction.paymentReference())
                .orElseThrow(() -> new IllegalArgumentException("Admission payment reference was not found"));
            AdmissionsDtos.ApplicationResponse applicationResponse =
                admissions.lockApplicationForPayment(initialAttempt.getApplicationId());
            AdmissionPaymentAttempt attempt = attempts.findForUpdate(institutionId, transaction.paymentReference())
                .orElseThrow(() -> new IllegalArgumentException("Admission payment reference was not found"));
            if (!transaction.paymentReference().equals(attempt.getPaymentReference())
                || transaction.amount().compareTo(attempt.getAmount()) != 0
                || !transaction.currency().equalsIgnoreCase(attempt.getCurrency())) {
                throw new IllegalArgumentException("Flutterwave transaction does not match the stored payment attempt");
            }

            if ("successful".equals(transaction.status())) {
                completeSuccessfulAttempt(institutionId, attempt, transaction, applicationResponse);
            } else if ("failed".equals(transaction.status())
                && attempt.getStatus() == AdmissionPaymentAttemptStatus.PENDING) {
                attempt.markFailed(transaction.transactionId());
                audit.recordForInstitution(institutionId, null, "ADMISSION_FEE_PAYMENT_FAILED",
                    "ADMISSION_PAYMENT_ATTEMPT", attempt.getId().toString(), attempt.getPaymentReference());
            }
        } finally {
            if (previousInstitutionId == null) TenantContext.clear();
            else TenantContext.setInstitutionId(previousInstitutionId);
        }
    }

    private void completeSuccessfulAttempt(UUID institutionId, AdmissionPaymentAttempt attempt,
                                            FlutterwaveClient.VerifiedTransaction transaction,
                                            AdmissionsDtos.ApplicationResponse applicationResponse) {
        if (attempt.getStatus() == AdmissionPaymentAttemptStatus.DUPLICATE
            && transaction.transactionId().equals(attempt.getProviderTransactionId())) {
            return;
        }
        if (attempt.getStatus() == AdmissionPaymentAttemptStatus.PAID) {
            if (!transaction.transactionId().equals(attempt.getProviderTransactionId())) {
                AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(
                    attempt.getApplicationId(), institutionId)
                    .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
                application.record("Additional successful payment transaction requires finance reconciliation ("
                    + transaction.transactionId() + ")", "SYSTEM", null);
                audit.recordForInstitution(institutionId, null, "ADMISSION_FEE_PAYMENT_DUPLICATE_TRANSACTION",
                    "ADMISSION_PAYMENT_ATTEMPT", attempt.getId().toString(), transaction.transactionId());
            }
            return;
        }

        AdmissionApplication application = applications.findForUpdateByIdAndInstitutionId(
            attempt.getApplicationId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));

        if (application.isApplicationFeeVerified()) {
            attempt.markDuplicate(transaction.transactionId());
            application.record("Additional application fee payment requires finance reconciliation ("
                + attempt.getPaymentReference() + ")", "SYSTEM", null);
            audit.recordForInstitution(institutionId, null, "ADMISSION_FEE_PAYMENT_DUPLICATE",
                "ADMISSION_PAYMENT_ATTEMPT", attempt.getId().toString(), attempt.getPaymentReference());
            return;
        }

        admissions.verifyApplicationFeeFromProvider(attempt.getApplicationId(), attempt.getPaymentReference(),
            transaction.amount(), transaction.currency(), "Flutterwave");
        attempt.markPaid(transaction.transactionId());
        attempts.findForUpdateByApplicationAndStatus(institutionId, attempt.getApplicationId(),
            AdmissionPaymentAttemptStatus.PENDING).stream()
            .filter(other -> !other.getId().equals(attempt.getId()))
            .forEach(AdmissionPaymentAttempt::markExpired);

        notifications.queueSystemEmail(institutionId, null, applicationResponse.email(),
            "Application fee payment confirmed",
            "Your " + applicationResponse.applicationFeeCurrency() + " " + transaction.amount()
                + " application fee for reference " + applicationResponse.reference()
                + " has been verified. Your application is now submitted. Payment reference: "
                + attempt.getPaymentReference() + ".");
        audit.recordForInstitution(institutionId, null, "ADMISSION_FEE_PAYMENT_VERIFIED",
            "ADMISSION_PAYMENT_ATTEMPT", attempt.getId().toString(), attempt.getPaymentReference());
    }
}
