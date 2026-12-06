package com.server.TIMS.finance.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.domain.PaymentProviderEvent;
import com.server.TIMS.finance.domain.PaymentProviderEventStatus;
import com.server.TIMS.finance.repository.PaymentProviderEventRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentProviderWebhookEventStateService {
    private final PaymentProviderEventRepository events;
    private final AuditService audit;

    public PaymentProviderWebhookEventStateService(PaymentProviderEventRepository events, AuditService audit) {
        this.events = events;
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public UUID recordReceived(String provider, String eventId, String payloadHash, String paymentReference) {
        UUID institutionId = TenantContext.requireInstitutionId();
        PaymentProviderEvent event = new PaymentProviderEvent(
            provider, eventId, payloadHash, PaymentProviderEventStatus.RECEIVED, paymentReference);
        event.assignInstitutionId(institutionId);
        return events.save(event).getId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markIgnored(UUID eventId, String reason) {
        PaymentProviderEvent event = event(eventId);
        event.markIgnored(reason);
        events.save(event);
        audit.record(null, "PAYMENT_PROVIDER_EVENT_IGNORED", "PAYMENT_PROVIDER_EVENT",
            event.getId().toString(), "Tenant payment provider event ignored");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID eventId, String reason) {
        PaymentProviderEvent event = event(eventId);
        event.markFailed(reason);
        events.save(event);
        audit.record(null, "PAYMENT_PROVIDER_EVENT_FAILED", "PAYMENT_PROVIDER_EVENT",
            event.getProviderEventId(), "Tenant payment provider event processing failed");
    }

    private PaymentProviderEvent event(UUID eventId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return events.findByIdAndInstitutionId(eventId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Payment provider event was not persisted"));
    }
}
