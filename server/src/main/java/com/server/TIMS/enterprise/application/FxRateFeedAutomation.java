package com.server.TIMS.enterprise.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.enterprise.domain.FxRate;
import com.server.TIMS.enterprise.repository.FxRateRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class FxRateFeedAutomation {
    private static final Logger LOGGER = LoggerFactory.getLogger(FxRateFeedAutomation.class);
    private static final int MAX_FEED_BYTES = 1_000_000;
    private static final int MAX_RATES = 1_000;

    private final String feedUrl;
    private final String token;
    private final ObjectMapper objectMapper;
    private final InstitutionRepository institutions;
    private final FxRateRepository fxRates;
    private final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    public FxRateFeedAutomation(
        @Value("${app.finance.fx-feed.url:}") String feedUrl,
        @Value("${app.finance.fx-feed.token:}") String token,
        ObjectMapper objectMapper,
        InstitutionRepository institutions,
        FxRateRepository fxRates
    ) {
        this.feedUrl = feedUrl == null ? "" : feedUrl.trim();
        this.token = token == null ? "" : token.trim();
        this.objectMapper = objectMapper;
        this.institutions = institutions;
        this.fxRates = fxRates;
    }

    @Scheduled(fixedDelayString = "${app.finance.fx-feed.interval-ms:86400000}")
    @Transactional
    public void synchronize() {
        if (feedUrl.isBlank()) return;
        URI uri = URI.create(feedUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
            || uri.getUserInfo() != null || uri.getFragment() != null) {
            throw new IllegalStateException("FX feed URL must be an HTTPS URL without user info or a fragment");
        }

        HttpRequest.Builder request = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(30))
            .header("Accept", "application/json")
            .GET();
        if (!token.isBlank()) request.header("Authorization", "Bearer " + token);
        try {
            HttpResponse<java.io.InputStream> response = client.send(
                request.build(), HttpResponse.BodyHandlers.ofInputStream());
            try (java.io.InputStream body = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException("FX feed returned HTTP " + response.statusCode());
                }
                byte[] bytes = body.readNBytes(MAX_FEED_BYTES + 1);
                if (bytes.length > MAX_FEED_BYTES) {
                    throw new IllegalStateException("FX feed response exceeds the 1 MB limit");
                }
                importRates(objectMapper.readTree(bytes));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("FX feed synchronization was interrupted", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("FX feed could not be reached or returned invalid JSON", exception);
        }
    }

    void importRates(JsonNode document) {
        JsonNode rows = document == null ? null : document.get("rates");
        if (rows == null || !rows.isArray() || rows.isEmpty() || rows.size() > MAX_RATES) {
            throw new IllegalArgumentException("FX feed must contain between 1 and 1000 rates");
        }

        LocalDate today = LocalDate.now();
        Set<String> keys = new HashSet<>();
        List<RateRow> validated = new ArrayList<>(rows.size());
        for (JsonNode row : rows) {
            UUID institutionId = uuid(row, "institutionId");
            String base = currency(row, "baseCurrency");
            String quote = currency(row, "quoteCurrency");
            if (base.equals(quote)) throw new IllegalArgumentException("FX base and quote currencies must differ");

            JsonNode rateNode = row.get("rate");
            if (rateNode == null || !rateNode.isNumber()) {
                throw new IllegalArgumentException("FX rate must be a JSON number");
            }
            BigDecimal rate = rateNode.decimalValue();
            if (rate.signum() <= 0) {
                throw new IllegalArgumentException("FX rate must be positive and fit DECIMAL(14,6)");
            }
            try {
                rate = rate.setScale(6, java.math.RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("FX rate must be positive and fit DECIMAL(14,6)", exception);
            }
            if (rate.precision() > 14) {
                throw new IllegalArgumentException("FX rate must be positive and fit DECIMAL(14,6)");
            }

            JsonNode dateNode = row.get("effectiveDate");
            if (dateNode == null || !dateNode.isTextual()) {
                throw new IllegalArgumentException("FX effectiveDate must use ISO date format");
            }
            LocalDate effectiveDate;
            try {
                effectiveDate = LocalDate.parse(dateNode.asText());
            } catch (java.time.DateTimeException exception) {
                throw new IllegalArgumentException("FX effectiveDate must use ISO date format", exception);
            }
            if (effectiveDate.isAfter(today) || effectiveDate.isBefore(today.minusDays(14))) {
                throw new IllegalArgumentException("FX effectiveDate must be within the last 14 days");
            }
            String key = institutionId + "|" + base + "|" + quote + "|" + effectiveDate;
            if (!keys.add(key)) throw new IllegalArgumentException("FX feed contains a duplicate rate key");
            if (institutions.findById(institutionId).filter(institution -> institution.isActive()).isEmpty()) {
                throw new IllegalArgumentException("FX feed references an unknown or inactive institution");
            }
            validated.add(new RateRow(institutionId, base, quote, rate, effectiveDate));
        }

        int saved = 0;
        for (RateRow row : validated) {
            FxRate existing = fxRates.findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDate(
                row.institutionId(), row.baseCurrency(), row.quoteCurrency(), row.effectiveDate()).orElse(null);
            if (existing == null) {
                FxRate rate = new FxRate(row.baseCurrency(), row.quoteCurrency(), row.rate(), row.effectiveDate());
                rate.assignInstitutionId(row.institutionId());
                fxRates.save(rate);
            } else if (existing.isActive()) {
                existing.updateRate(row.rate());
                fxRates.save(existing);
            }
            saved++;
        }
        LOGGER.info("Synchronized {} effective-dated FX rates", saved);
    }

    private UUID uuid(JsonNode row, String field) {
        JsonNode value = row == null ? null : row.get(field);
        if (value == null || !value.isTextual()) {
            throw new IllegalArgumentException("FX feed rate requires " + field);
        }
        try {
            return UUID.fromString(value.asText());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("FX feed contains an invalid institutionId", exception);
        }
    }

    private String currency(JsonNode row, String field) {
        JsonNode value = row == null ? null : row.get(field);
        if (value == null || !value.isTextual()) {
            throw new IllegalArgumentException("FX feed rate requires " + field);
        }
        String normalized = value.asText().trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(field + " must be a three-letter currency code");
        }
        return normalized;
    }

    private record RateRow(UUID institutionId, String baseCurrency, String quoteCurrency,
                           BigDecimal rate, LocalDate effectiveDate) {}
}
