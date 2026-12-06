package com.server.TIMS.finance.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.finance.repository.PaymentProviderEventRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentProviderWebhookService {
    private final PaymentProviderEventRepository events;
    private final PaymentProviderConfiguration configuration;
    private final ObjectMapper objectMapper;
    private final PaymentProviderWebhookEventStateService eventState;
    private final PaymentProviderWebhookProcessor processor;

    public PaymentProviderWebhookService(PaymentProviderEventRepository events,
                                         PaymentProviderConfiguration configuration,
                                         ObjectMapper objectMapper,
                                         PaymentProviderWebhookEventStateService eventState,
                                         PaymentProviderWebhookProcessor processor) {
        this.events = events;
        this.configuration = configuration;
        this.objectMapper = objectMapper;
        this.eventState = eventState;
        this.processor = processor;
    }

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
        } catch (IOException exception) {
            throw new IllegalArgumentException("Payment provider webhook payload is invalid", exception);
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
            if (!existing.get().getPayloadHash().equals(payloadHash)) {
                throw new IllegalArgumentException("Provider event ID was already used with different payment data");
            }
            return new WebhookResponse(normalizedProvider, eventId, "DUPLICATE", paymentReference);
        }

        UUID persistedEventId = eventState.recordReceived(
            normalizedProvider, eventId, payloadHash, paymentReference);

        String status = text(payload, "status", "eventStatus", "paymentStatus");
        if (!isSuccessfulStatus(status)) {
            eventState.markIgnored(persistedEventId, "Provider event status is not successful: " + status);
            return new WebhookResponse(normalizedProvider, eventId, "IGNORED", paymentReference);
        }

        try {
            processor.process(persistedEventId, normalizedProvider, eventId, paymentReference, payload);
            return new WebhookResponse(normalizedProvider, eventId, "PROCESSED", paymentReference);
        } catch (RuntimeException exception) {
            eventState.markFailed(persistedEventId, exception.getMessage());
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
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not validate payment provider signature", exception);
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

    public record WebhookResponse(String provider, String eventId, String status, String paymentReference) {}
}
