package com.server.TIMS.finance.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.admissions.application.AdmissionsService;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.domain.PaymentProviderEvent;
import com.server.TIMS.finance.domain.PaymentProviderEventStatus;
import com.server.TIMS.finance.repository.PaymentProviderEventRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentProviderWebhookService {
    private final PaymentProviderEventRepository events;
    private final PaymentProviderConfiguration configuration;
    private final FinanceService finance;
    private final AdmissionsService admissions;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public PaymentProviderWebhookService(PaymentProviderEventRepository events,
                                         PaymentProviderConfiguration configuration,
                                         FinanceService finance, AdmissionsService admissions, ObjectMapper objectMapper,
                                         AuditService audit) {
        this.events = events;
        this.configuration = configuration;
        this.finance = finance;
        this.admissions = admissions;
        this.objectMapper = objectMapper;
        this.audit = audit;
    }

    @Transactional
    public WebhookResponse process(String provider, String signature, byte[] body) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalizedProvider = normalizeProvider(provider);
        String secret = configuration.secret(normalizedProvider);
        if (secret == null || secret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Payment provider webhook secret is not configured");
        }
        if (!validSignature(secret, signature, body)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Payment provider webhook signature is invalid");
        }

        final JsonNode payload;
        try {
            payload = objectMapper.readTree(body);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Payment provider webhook payload is invalid");
        }
        String eventId = text(payload, "eventId", "providerEventId", "id");
        String paymentReference = text(payload, "paymentReference", "reference", "txRef", "transactionReference");
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Payment provider event ID is required");
        }
        if (eventId.length() > 100) eventId = eventId.substring(0, 100);
        if (paymentReference == null || paymentReference.isBlank() || paymentReference.length() > 60) {
            throw new IllegalArgumentException("Payment provider payment reference is required and must be at most 60 characters");
        }

        String payloadHash = sha256(body);
        var existing = events.findByInstitutionIdAndProviderAndProviderEventId(
            institutionId, normalizedProvider, eventId);
        if (existing.isPresent()) {
            if (!existing.get().getPayloadHash().equals(payloadHash)
                && existing.get().getStatus() != PaymentProviderEventStatus.DUPLICATE) {
                throw new IllegalArgumentException("Provider event ID was already used with different payment data");
            }
            existing.get().markDuplicate();
            events.save(existing.get());
            return new WebhookResponse(normalizedProvider, eventId, "DUPLICATE", paymentReference);
        }

        PaymentProviderEvent event = new PaymentProviderEvent(
            normalizedProvider, eventId, payloadHash, PaymentProviderEventStatus.RECEIVED, paymentReference);
        event.assignInstitutionId(institutionId);
        events.save(event);

        String status = text(payload, "status", "eventStatus", "paymentStatus");
        if (!isSuccessfulStatus(status)) {
            event.markIgnored("Provider event status is not successful: " + status);
            events.save(event);
            audit.record(null, "PAYMENT_PROVIDER_EVENT_IGNORED", "PAYMENT_PROVIDER_EVENT",
                event.getId().toString(), "Tenant payment provider event ignored");
            return new WebhookResponse(normalizedProvider, eventId, "IGNORED", paymentReference);
        }

        try {
            UUID applicationId = uuid(payload, "applicationId");
            UUID studentId = uuid(payload, "studentId");
            String currency = text(payload, "currency");
            BigDecimal amount = decimal(payload, "amount");
            String paymentMethod = text(payload, "paymentMethod", "channel");
            boolean exactlyOnePaymentSubject = (studentId == null) != (applicationId == null);
            if (currency == null || amount == null || !exactlyOnePaymentSubject) {
                throw new IllegalArgumentException("Exactly one of studentId or applicationId, plus currency and amount, is required for a successful provider event");
            }
            if (!currency.trim().matches("[A-Za-z]{3}")) {
                throw new IllegalArgumentException("Payment currency must be a three-letter ISO code");
            }
            String normalizedCurrency = currency.trim().toUpperCase(Locale.ROOT);
            if (amount.stripTrailingZeros().scale() > 2) {
                throw new IllegalArgumentException("Payment amount must not have more than two decimal places");
            }
            amount = amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
            if (applicationId != null) {
                admissions.verifyApplicationFeeFromProvider(applicationId, paymentReference, amount,
                    normalizedCurrency, normalizedProvider);
            } else {
                finance.processProviderPayment(
                    paymentReference, eventId, studentId, normalizedCurrency,
                    amount, paymentMethod == null || paymentMethod.isBlank() ? normalizedProvider : paymentMethod);
            }
            event.markProcessed();
            events.save(event);
            audit.record(null, "PAYMENT_PROVIDER_EVENT_PROCESSED", "PAYMENT_PROVIDER_EVENT",
                eventId, "Tenant payment provider event processed");
            return new WebhookResponse(normalizedProvider, eventId, "PROCESSED", paymentReference);
        } catch (RuntimeException exception) {
            event.markFailed(exception.getMessage());
            events.save(event);
            audit.record(null, "PAYMENT_PROVIDER_EVENT_FAILED", "PAYMENT_PROVIDER_EVENT",
                eventId, "Tenant payment provider event processing failed");
            throw exception;
        }
    }

    private boolean validSignature(String secret, String signature, byte[] body) {
        if (signature == null || signature.isBlank()) return false;
        String normalized = signature.startsWith("sha256=") ? signature.substring(7) : signature;
        if (!normalized.matches("[0-9a-fA-F]{64}")) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(body));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                normalized.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            return false;
        }
    }

    private String sha256(byte[] body) {
        try {
            return HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(body));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable");
        }
    }

    private boolean isSuccessfulStatus(String status) {
        if (status == null) return false;
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "SUCCESS", "SUCCEEDED", "SUCCESSFUL", "PAID", "COMPLETED", "COMPLETE", "CAPTURED" -> true;
            default -> false;
        };
    }

    private String normalizeProvider(String provider) {
        if (provider == null || provider.isBlank()) throw new IllegalArgumentException("Payment provider is required");
        String normalized = provider.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        if (normalized.isBlank() || normalized.length() > 60) {
            throw new IllegalArgumentException("Payment provider name is invalid");
        }
        return normalized;
    }

    private String text(JsonNode payload, String... fields) {
        for (String field : fields) {
            JsonNode node = payload.get(field);
            if (node != null && node.isTextual() && !node.asText().isBlank()) return node.asText().trim();
        }
        return null;
    }

    private UUID uuid(JsonNode payload, String field) {
        String value = text(payload, field);
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(field + " must be a valid UUID");
        }
    }

    private BigDecimal decimal(JsonNode payload, String field) {
        JsonNode node = payload.get(field);
        if (node == null) return null;
        try {
            if (node.isNumber()) return node.decimalValue();
            if (node.isTextual()) return new BigDecimal(node.asText().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Payment amount is invalid");
        }
        return null;
    }

    public record WebhookResponse(String provider, String eventId, String status, String paymentReference) {}
}
