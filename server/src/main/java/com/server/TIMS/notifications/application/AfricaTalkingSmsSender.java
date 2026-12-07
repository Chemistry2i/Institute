package com.server.TIMS.notifications.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.notifications.domain.NotificationChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

@Component
public class AfricaTalkingSmsSender implements NotificationProvider {
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String username;
    private final String apiKey;
    private final String senderId;

    public AfricaTalkingSmsSender(
                                  @Value("${app.notifications.africastalking.base-url:https://api.africastalking.com}") String baseUrl,
                                  @Value("${app.notifications.africastalking.username:}") String username,
                                  @Value("${app.notifications.africastalking.api-key:}") String apiKey,
                                  @Value("${app.notifications.africastalking.sender-id:}") String senderId) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.username = username;
        this.apiKey = apiKey;
        this.senderId = senderId;
    }

    public void testConnection() {
        if (!isConfigured()) {
            throw new NotificationDeliveryException("Africa's Talking SMS is not configured", false);
        }
        try {
            restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/version1/user").queryParam("username", username).build())
                .header("apiKey", apiKey)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw new NotificationDeliveryException(
                "Africa's Talking returned HTTP " + exception.getStatusCode().value(), true, exception);
        } catch (RestClientException exception) {
            throw new NotificationDeliveryException("Africa's Talking connection failed", true, exception);
        }
    }

    public String send(String recipient, String message) {
        if (username.isBlank() || apiKey.isBlank()) {
            throw new NotificationDeliveryException("Africa's Talking SMS is not configured", false);
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("username", username);
        form.add("to", recipient);
        form.add("message", message);
        if (!senderId.isBlank()) form.add("from", senderId);

        String response;
        try {
            response = restClient.post()
                .uri("/version1/messaging")
                .header("apiKey", apiKey)
                .accept(MediaType.APPLICATION_JSON)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);
        } catch (RestClientResponseException exception) {
            throw new NotificationDeliveryException(
                "Africa's Talking returned HTTP " + exception.getStatusCode().value(), true, exception);
        } catch (RestClientException exception) {
            throw new NotificationDeliveryException("Africa's Talking could not be reached", true, exception);
        }

        try {
            JsonNode recipients = objectMapper.readTree(response).path("SMSMessageData").path("Recipients");
            if (!recipients.isArray() || recipients.isEmpty()) {
                throw new NotificationDeliveryException("Africa's Talking returned no recipient delivery status", true);
            }
            JsonNode result = recipients.get(0);
            if (!"Success".equalsIgnoreCase(result.path("status").asText())) {
                throw new NotificationDeliveryException(
                    "Africa's Talking rejected the SMS (status " + result.path("statusCode").asText("unknown") + ")", true);
            }
            String messageId = result.path("messageId").asText();
            return messageId.isBlank() ? null : messageId;
        } catch (NotificationDeliveryException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new NotificationDeliveryException("Africa's Talking returned an invalid response", true, exception);
        }
    }

    public boolean isConfigured() {
        return !username.isBlank() && !apiKey.isBlank();
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public String send(String recipient, String subject, String body) {
        return send(recipient, body);
    }
}
