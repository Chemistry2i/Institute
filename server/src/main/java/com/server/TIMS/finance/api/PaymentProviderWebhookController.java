package com.server.TIMS.finance.api;

import com.server.TIMS.finance.application.PaymentProviderWebhookService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/finance/payment-provider-webhooks")
public class PaymentProviderWebhookController {
    private final PaymentProviderWebhookService webhooks;

    public PaymentProviderWebhookController(PaymentProviderWebhookService webhooks) {
        this.webhooks = webhooks;
    }

    @PostMapping(value = "/{provider}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PaymentProviderWebhookService.WebhookResponse receive(
        @PathVariable String provider,
        @RequestHeader(value = "X-Payment-Signature", required = false) String signature,
        @RequestBody byte[] body) {
        return webhooks.process(provider, signature, body);
    }
}
