package com.server.TIMS.finance.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.admissions.application.AdmissionsService;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.domain.PaymentProviderEvent;
import com.server.TIMS.finance.repository.PaymentProviderEventRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
public class PaymentProviderWebhookProcessor {
    private final PaymentProviderEventRepository events;
    private final FinanceService finance;
    private final AdmissionsService admissions;
    private final AuditService audit;

    public PaymentProviderWebhookProcessor(PaymentProviderEventRepository events, FinanceService finance,
                                           AdmissionsService admissions, AuditService audit) {
        this.events = events;
        this.finance = finance;
        this.admissions = admissions;
        this.audit = audit;
    }

    @Transactional
    public void process(UUID eventId, String provider, String providerEventId,
                        String paymentReference, JsonNode payload) {
        UUID institutionId = TenantContext.requireInstitutionId();
        PaymentProviderEvent event = events.findByIdAndInstitutionId(eventId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Payment provider event was not persisted"));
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
                normalizedCurrency, provider);
        } else {
            finance.processProviderPayment(paymentReference, providerEventId, studentId, normalizedCurrency,
                amount, paymentMethod == null || paymentMethod.isBlank() ? provider : paymentMethod);
        }
        event.markProcessed();
        events.save(event);
        audit.record(null, "PAYMENT_PROVIDER_EVENT_PROCESSED", "PAYMENT_PROVIDER_EVENT",
            providerEventId, "Tenant payment provider event processed");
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
}
