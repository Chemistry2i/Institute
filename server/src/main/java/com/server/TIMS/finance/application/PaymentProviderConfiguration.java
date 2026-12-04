package com.server.TIMS.finance.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "app.finance.payment-providers")
public class PaymentProviderConfiguration {
    private String defaultSecret;
    private Map<String, String> secrets = new LinkedHashMap<>();

    public String getDefaultSecret() { return defaultSecret; }
    public void setDefaultSecret(String defaultSecret) { this.defaultSecret = defaultSecret; }
    public Map<String, String> getSecrets() { return secrets; }
    public void setSecrets(Map<String, String> secrets) {
        this.secrets = secrets == null ? new LinkedHashMap<>() : secrets;
    }

    public boolean isConfigured(String provider) {
        String secret = secret(provider);
        return secret != null && !secret.isBlank();
    }

    public String secret(String provider) {
        if (provider != null) {
            String providerSecret = secrets.get(provider.toLowerCase(java.util.Locale.ROOT));
            if (providerSecret != null && !providerSecret.isBlank()) return providerSecret;
        }
        return defaultSecret;
    }
}
