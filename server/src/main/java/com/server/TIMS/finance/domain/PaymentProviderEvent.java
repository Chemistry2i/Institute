package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "payment_provider_events", uniqueConstraints = {
    @UniqueConstraint(name = "uq_payment_provider_events_provider_event",
        columnNames = {"institution_id", "provider", "provider_event_id"})
})
public class PaymentProviderEvent extends InstitutionScopedEntity {
    @Column(nullable = false, length = 60)
    private String provider;

    @Column(name = "provider_event_id", nullable = false, length = 100)
    private String providerEventId;

    @Column(name = "payload_hash", nullable = false, length = 64)
    private String payloadHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProviderEventStatus status;

    @Column(name = "payment_reference", length = 60)
    private String paymentReference;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    protected PaymentProviderEvent() {}

    public PaymentProviderEvent(String provider, String providerEventId, String payloadHash,
                                PaymentProviderEventStatus status, String paymentReference) {
        this.provider = provider;
        this.providerEventId = providerEventId;
        this.payloadHash = payloadHash;
        this.status = status;
        this.paymentReference = paymentReference;
    }

    public String getProvider() { return provider; }
    public String getProviderEventId() { return providerEventId; }
    public String getPayloadHash() { return payloadHash; }
    public PaymentProviderEventStatus getStatus() { return status; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getProcessedAt() { return processedAt; }
    public String getErrorMessage() { return errorMessage; }

    public void markDuplicate() {
        status = PaymentProviderEventStatus.DUPLICATE;
        processedAt = Instant.now();
    }

    public void markProcessed() {
        status = PaymentProviderEventStatus.PROCESSED;
        processedAt = Instant.now();
        errorMessage = null;
    }

    public void markFailed(String errorMessage) {
        status = PaymentProviderEventStatus.FAILED;
        processedAt = Instant.now();
        this.errorMessage = errorMessage == null ? "Provider event processing failed"
            : errorMessage.substring(0, Math.min(errorMessage.length(), 1000));
    }

    public void markIgnored(String reason) {
        status = PaymentProviderEventStatus.IGNORED;
        processedAt = Instant.now();
        this.errorMessage = reason;
    }
}
