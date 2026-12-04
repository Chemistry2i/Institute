package com.server.TIMS.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class WebhookSignatureVerifier {
    private final String paymentWebhookSecret;
    private final String smsWebhookSecret;

    public WebhookSignatureVerifier(
            @Value("${app.webhooks.payment-secret:}") String paymentWebhookSecret,
            @Value("${app.webhooks.sms-secret:}") String smsWebhookSecret) {
        this.paymentWebhookSecret = paymentWebhookSecret == null ? "" : paymentWebhookSecret.trim();
        this.smsWebhookSecret = smsWebhookSecret == null ? "" : smsWebhookSecret.trim();
    }

    public void verifyPaymentWebhook(String signatureHeader, String payload) {
        verifyHmac(paymentWebhookSecret, signatureHeader, payload, "Invalid payment webhook signature");
    }

    public void verifySmsWebhook(String signatureHeader, String payload) {
        verifyHmac(smsWebhookSecret, signatureHeader, payload, "Invalid SMS delivery-report signature");
    }

    private void verifyHmac(String secret, String signatureHeader, String payload, String errorMessage) {
        if (secret.isBlank()) {
            throw new IllegalStateException("Webhook signature verification is not configured");
        }
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new SecurityException(errorMessage);
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(
                mac.doFinal((payload == null ? "" : payload).getBytes(StandardCharsets.UTF_8)));
            String provided = signatureHeader.trim().toLowerCase().replace("sha256=", "");
            if (!provided.matches("[0-9a-f]{64}")) throw new SecurityException(errorMessage);
            if (!MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    provided.getBytes(StandardCharsets.UTF_8))) {
                throw new SecurityException(errorMessage);
            }
        } catch (SecurityException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SecurityException(errorMessage, ex);
        }
    }
}
