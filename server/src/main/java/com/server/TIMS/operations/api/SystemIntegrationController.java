package com.server.TIMS.operations.api;

import com.server.TIMS.notifications.application.AfricaTalkingSmsSender;
import com.server.TIMS.notifications.application.EmailNotificationSender;
import com.server.TIMS.finance.application.PaymentProviderConfiguration;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.notifications.application.NotificationDeliveryException;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/administration/integrations")
public class SystemIntegrationController {
    private final EmailNotificationSender emailSender;
    private final AfricaTalkingSmsSender smsSender;
    private final PaymentProviderConfiguration paymentProviders;
    private final AuditService auditService;

    public SystemIntegrationController(EmailNotificationSender emailSender, AfricaTalkingSmsSender smsSender,
                                       PaymentProviderConfiguration paymentProviders, AuditService auditService) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.paymentProviders = paymentProviders;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read')")
    public List<IntegrationStatus> list() {
        return List.of(
            new IntegrationStatus("smtp", "Email delivery (SMTP)", "EMAIL",
                emailSender.isConfigured() ? "CONFIGURED" : "NOT_CONFIGURED", true),
            new IntegrationStatus("africas-talking", "SMS delivery (Africa's Talking)", "SMS",
                smsSender.isConfigured() ? "CONFIGURED" : "NOT_CONFIGURED", true),
            new IntegrationStatus("payment-provider", "Payment provider webhook", "PAYMENT",
                paymentProviders.isConfigured("default") ? "CONFIGURED" : "NOT_CONFIGURED", false)
        );
    }

    @PostMapping("/{integrationId}/probe")
    @PreAuthorize("hasAuthority('administration:manage')")
    public IntegrationProbeResult probe(@PathVariable String integrationId) {
        Instant checkedAt = Instant.now();
        long startedAt = System.nanoTime();
        boolean configured = switch (integrationId) {
            case "smtp" -> emailSender.isConfigured();
            case "africas-talking" -> smsSender.isConfigured();
            case "payment-provider" -> paymentProviders.isConfigured("default");
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Integration not found");
        };
        String status;
        String detail;
        if (!configured) {
            status = "NOT_CONFIGURED";
            detail = "Required provider configuration is missing.";
        } else if ("payment-provider".equals(integrationId)) {
            status = "NOT_SUPPORTED";
            detail = "This is an inbound webhook; the institution cannot initiate a connectivity test to the payment provider.";
        } else {
            try {
                if ("smtp".equals(integrationId)) emailSender.testConnection();
                else smsSender.testConnection();
                status = "UP";
                detail = "Provider connection and authentication succeeded. No message was sent.";
            } catch (NotificationDeliveryException exception) {
                status = "DOWN";
                detail = exception.getMessage();
            }
        }
        long durationMillis = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
        IntegrationProbeResult result = new IntegrationProbeResult(integrationId, status, checkedAt,
            durationMillis, detail);
        UUID actorId = SecurityContextHolder.getContext().getAuthentication() != null
            && SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof TenantUserDetails actor
            ? actor.getUserId() : null;
        auditService.record(actorId, "PROBE", "SYSTEM_INTEGRATION", integrationId,
            status + " after " + durationMillis + "ms");
        return result;
    }

    public record IntegrationStatus(String id, String name, String channel, String configurationStatus,
                                    boolean probeSupported) { }
    public record IntegrationProbeResult(String id, String status, Instant checkedAt,
                                         long durationMillis, String detail) { }
}
