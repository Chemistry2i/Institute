package com.server.TIMS.admissions.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.admissions.api.AdmissionsDtos;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttempt;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttemptStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionPaymentAttemptRepository;
import com.server.TIMS.finance.application.StudentInvoicePaymentService;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AdmissionPaymentService {
    private final AdmissionPaymentAttemptRepository attempts;
    private final AdmissionsService admissions;
    private final FlutterwaveClient flutterwave;
    private final AdmissionPaymentCompletionService completion;
    private final StudentInvoicePaymentService studentInvoicePayments;
    private final String frontendBaseUrl;
    private final String webhookSecretHash;

    public AdmissionPaymentService(AdmissionPaymentAttemptRepository attempts, AdmissionsService admissions,
                                   FlutterwaveClient flutterwave, AdmissionPaymentCompletionService completion,
                                   StudentInvoicePaymentService studentInvoicePayments,
                                   @Value("${app.auth.frontend-base-url:http://localhost:3000}") String frontendBaseUrl,
                                   @Value("${app.admissions.flutterwave.webhook-secret-hash:}") String webhookSecretHash) {
        this.attempts = attempts;
        this.admissions = admissions;
        this.flutterwave = flutterwave;
        this.completion = completion;
        this.studentInvoicePayments = studentInvoicePayments;
        this.frontendBaseUrl = frontendBaseUrl;
        this.webhookSecretHash = webhookSecretHash == null ? "" : webhookSecretHash.trim();
    }

    @Transactional
    public AdmissionsDtos.ApplicantCheckoutResponse startApplicantCheckout(String reference, String applicantToken) {
        AdmissionsDtos.ApplicationResponse application =
            admissions.lockApplicantApplicationForPayment(reference, applicantToken);
        if (application.applicationFeeVerified()) {
            return new AdmissionsDtos.ApplicantCheckoutResponse(null, null, application.applicationFeeAmount(),
                application.applicationFeeCurrency(), null, true);
        }
        if (application.stage() != AdmissionStage.PENDING_PAYMENT
            || application.applicationFeeAmount() == null || application.applicationFeeAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This application is not waiting for an application fee payment");
        }

        UUID institutionId = TenantContext.requireInstitutionId();
        Instant now = Instant.now();
        var existingAttempts = attempts.findByInstitutionIdAndApplicationIdAndStatusOrderByCreatedAtDesc(
            institutionId, application.id(), AdmissionPaymentAttemptStatus.PENDING);
        for (AdmissionPaymentAttempt existing : existingAttempts) {
            if (existing.isCheckoutAvailable(now)) {
                return checkoutResponse(existing);
            }
            existing.markExpired();
        }

        String paymentReference = "FW-" + UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = now.plus(30, ChronoUnit.MINUTES);
        AdmissionPaymentAttempt attempt = new AdmissionPaymentAttempt(application.id(), paymentReference,
            application.applicationFeeAmount(), application.applicationFeeCurrency(), expiresAt);
        attempt.assignInstitutionId(institutionId);
        String checkoutUrl = flutterwave.createCheckout(attempt, application.email(),
            fullName(application), application.phone(), callbackUrl());
        attempt.setCheckoutUrl(checkoutUrl);
        attempts.save(attempt);
        return checkoutResponse(attempt);
    }

    public AdmissionsDtos.ApplicationResponse verifyApplicantPayment(String reference, String applicantToken,
            AdmissionsDtos.ApplicantPaymentVerificationRequest request) {
        AdmissionsDtos.ApplicationResponse application =
            admissions.lockApplicantApplicationForPayment(reference, applicantToken);
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionPaymentAttempt attempt = attempts.findByInstitutionIdAndApplicationIdAndPaymentReference(
                institutionId, application.id(), request.paymentReference())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Payment attempt was not found for this application"));
        FlutterwaveClient.VerifiedTransaction transaction = flutterwave.verifyTransaction(request.transactionId());
        if (!attempt.getPaymentReference().equals(transaction.paymentReference())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Flutterwave transaction does not match the payment attempt");
        }
        completion.complete(institutionId, transaction);
        return admissions.applicantApplication(reference, applicantToken);
    }

    public void processWebhook(String suppliedSecretHash, JsonNode payload) {
        validateWebhookSecret(suppliedSecretHash);
        JsonNode data = payload == null ? null : payload.path("data");
        String paymentReference = data == null ? "" : data.path("tx_ref").asText("");
        String transactionId = data == null ? "" : data.path("id").asText("");
        if (paymentReference.isBlank() || transactionId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Flutterwave webhook is missing its transaction reference");
        }
        AdmissionPaymentAttempt attempt = attempts.findByPaymentReference(paymentReference).orElse(null);
        if (attempt == null) {
            studentInvoicePayments.processWebhook(paymentReference, transactionId);
            return;
        }

        FlutterwaveClient.VerifiedTransaction transaction = flutterwave.verifyTransaction(transactionId);
        if (!paymentReference.equals(transaction.paymentReference())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Flutterwave webhook reference does not match the verified transaction");
        }
        completion.complete(attempt.getInstitutionId(), transaction);
    }

    private void validateWebhookSecret(String suppliedSecretHash) {
        if (webhookSecretHash.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Flutterwave webhook verification is not configured");
        }
        if (suppliedSecretHash == null || !MessageDigest.isEqual(
            webhookSecretHash.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            suppliedSecretHash.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Flutterwave webhook secret hash is invalid");
        }
    }

    private AdmissionsDtos.ApplicantCheckoutResponse checkoutResponse(AdmissionPaymentAttempt attempt) {
        return new AdmissionsDtos.ApplicantCheckoutResponse(attempt.getCheckoutUrl(), attempt.getPaymentReference(),
            attempt.getAmount(), attempt.getCurrency(), attempt.getExpiresAt(), false);
    }

    private String callbackUrl() {
        try {
            URI base = URI.create(frontendBaseUrl.trim());
            if (!("http".equalsIgnoreCase(base.getScheme()) || "https".equalsIgnoreCase(base.getScheme()))
                || base.getHost() == null || base.getUserInfo() != null) {
                throw new IllegalArgumentException();
            }
            return base.resolve("/admissions/online-application").toString();
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "The admissions payment return URL is invalid");
        }
    }

    private String fullName(AdmissionsDtos.ApplicationResponse application) {
        return String.join(" ", application.firstName(),
            application.middleName() == null ? "" : application.middleName(), application.lastName())
            .replaceAll("\\s+", " ").trim();
    }
}
