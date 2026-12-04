package com.server.TIMS.operations.api;

import com.server.TIMS.notifications.application.AfricaTalkingSmsSender;
import com.server.TIMS.notifications.application.EmailNotificationSender;
import com.server.TIMS.finance.application.PaymentProviderConfiguration;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/administration/integrations")
public class SystemIntegrationController {
    private final EmailNotificationSender emailSender;
    private final AfricaTalkingSmsSender smsSender;
    private final PaymentProviderConfiguration paymentProviders;

    public SystemIntegrationController(EmailNotificationSender emailSender, AfricaTalkingSmsSender smsSender,
                                       PaymentProviderConfiguration paymentProviders) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.paymentProviders = paymentProviders;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read')")
    public List<IntegrationStatus> list() {
        return List.of(
            new IntegrationStatus("smtp", "Email delivery (SMTP)", "EMAIL",
                emailSender.isConfigured() ? "CONFIGURED" : "NOT_CONFIGURED"),
            new IntegrationStatus("africas-talking", "SMS delivery (Africa's Talking)", "SMS",
                smsSender.isConfigured() ? "CONFIGURED" : "NOT_CONFIGURED"),
            new IntegrationStatus("payment-provider", "Payment provider webhook", "PAYMENT",
                paymentProviders.isConfigured("default") ? "CONFIGURED" : "NOT_CONFIGURED")
        );
    }

    public record IntegrationStatus(String id, String name, String channel, String configurationStatus) { }
}
