package com.server.TIMS.notifications.application;

import com.server.TIMS.notifications.domain.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Component
public class PushNotificationSender implements NotificationProvider {
    private final RestClient restClient;
    private final String pushEndpoint;
    private final String pushToken;

    public PushNotificationSender(
        @Value("${app.notifications.push.endpoint:}") String pushEndpoint,
        @Value("${app.notifications.push.token:}") String pushToken
    ) {
        this.pushEndpoint = pushEndpoint == null ? "" : pushEndpoint.trim();
        this.pushToken = pushToken == null ? "" : pushToken.trim();
        this.restClient = RestClient.create();
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public boolean isConfigured() {
        return !pushEndpoint.isBlank();
    }

    @Override
    public String send(String recipient, String subject, String body) {
        if (!isConfigured()) throw new NotificationDeliveryException("Push provider is not configured", false);
        try {
            restClient.post()
                .uri(pushEndpoint)
                .header("Authorization", pushToken.isBlank() ? "" : "Bearer " + pushToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("recipient", recipient, "title", subject, "body", body))
                .retrieve()
                .toBodilessEntity();
            return null;
        } catch (RestClientResponseException exception) {
            throw new NotificationDeliveryException(
                "Push provider returned HTTP " + exception.getStatusCode().value(), true, exception);
        } catch (RestClientException exception) {
            throw new NotificationDeliveryException("Push provider could not be reached", true, exception);
        }
    }
}
