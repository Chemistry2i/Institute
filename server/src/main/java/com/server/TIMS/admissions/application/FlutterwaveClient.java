package com.server.TIMS.admissions.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.admissions.domain.AdmissionPaymentAttempt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.Map;

@Component
public class FlutterwaveClient {
    private final RestClient restClient;
    private final String secretKey;

    public FlutterwaveClient(
        @Value("${app.admissions.flutterwave.base-url:https://api.flutterwave.com}") String baseUrl,
        @Value("${app.admissions.flutterwave.secret-key:}") String secretKey
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.secretKey = secretKey == null ? "" : secretKey.trim();
    }

    public String createCheckout(AdmissionPaymentAttempt attempt, String customerEmail,
                                 String customerName, String customerPhone, String redirectUrl) {
        return createCheckout(attempt.getPaymentReference(), attempt.getAmount(), attempt.getCurrency(),
            customerEmail, customerName, customerPhone, redirectUrl,
            "Application fee", "Application fee payment");
    }

    public String createCheckout(String paymentReference, BigDecimal amount, String currency,
                                 String customerEmail, String customerName, String customerPhone,
                                 String redirectUrl, String title, String description) {
        requireConfigured();
        Map<String, Object> checkoutRequest = Map.of(
            "tx_ref", paymentReference,
            "amount", amount.toPlainString(),
            "currency", currency,
            "payment_options", "card,mobilemoneyuganda",
            "redirect_url", redirectUrl,
            "customer", Map.of(
                "email", customerEmail,
                "name", customerName,
                "phonenumber", customerPhone
            ),
            "customizations", Map.of(
                "title", title,
                "description", description
            )
        );

        JsonNode response = post("/v3/payments", checkoutRequest);
        JsonNode linkNode = response.path("data").path("link");
        if (!"success".equalsIgnoreCase(response.path("status").asText())
            || !linkNode.isTextual() || !isFlutterwaveCheckoutUrl(linkNode.asText())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Flutterwave did not return a valid hosted checkout link");
        }
        return linkNode.asText();
    }

    public VerifiedTransaction verifyTransaction(String transactionId) {
        requireConfigured();
        if (transactionId == null || !transactionId.matches("[0-9]{1,30}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Flutterwave transaction ID is invalid");
        }
        JsonNode response;
        try {
            response = restClient.get()
                .uri("/v3/transactions/{id}/verify", transactionId)
                .header("Authorization", "Bearer " + secretKey)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Flutterwave transaction verification could not be completed", exception);
        }
        JsonNode data = response == null ? null : response.path("data");
        if (data == null || data.isMissingNode() || data.isNull()
            || !"success".equalsIgnoreCase(response.path("status").asText())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Flutterwave did not return a verifiable transaction");
        }
        JsonNode amountNode = data.path("amount");
        BigDecimal amount = amountNode.isNumber()
            ? amountNode.decimalValue()
            : parseAmount(amountNode.asText(null));
        if (amount == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Flutterwave returned an invalid transaction amount");
        }
        return new VerifiedTransaction(
            data.path("id").asText(transactionId),
            data.path("tx_ref").asText(),
            amount,
            data.path("currency").asText(),
            data.path("status").asText().toLowerCase(java.util.Locale.ROOT)
        );
    }

    private JsonNode post(String path, Object body) {
        try {
            JsonNode response = restClient.post()
                .uri(path)
                .header("Authorization", "Bearer " + secretKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Flutterwave returned an empty checkout response");
            }
            return response;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Flutterwave checkout could not be initialized", exception);
        }
    }

    private void requireConfigured() {
        if (secretKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Flutterwave payments are not configured");
        }
    }

    private boolean isFlutterwaveCheckoutUrl(String value) {
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme())
                && "checkout.flutterwave.com".equalsIgnoreCase(uri.getHost())
                && uri.getUserInfo() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private BigDecimal parseAmount(String amount) {
        if (amount == null) return null;
        try {
            return new BigDecimal(amount);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public record VerifiedTransaction(String transactionId, String paymentReference, BigDecimal amount,
                                      String currency, String status) {}
}
