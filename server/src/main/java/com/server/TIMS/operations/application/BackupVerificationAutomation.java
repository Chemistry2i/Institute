package com.server.TIMS.operations.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.operations.domain.BackupVerificationRun;
import com.server.TIMS.operations.repository.BackupVerificationRunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

@Component
public class BackupVerificationAutomation {
    private static final Logger LOGGER = LoggerFactory.getLogger(BackupVerificationAutomation.class);
    private final String verificationUrl;
    private final String token;
    private final BackupVerificationRunRepository runs;
    private final ObjectMapper objectMapper;
    private final HttpClient client;

    public BackupVerificationAutomation(
        @Value("${app.backup.verification-url:}") String verificationUrl,
        @Value("${app.backup.verification-token:}") String token,
        BackupVerificationRunRepository runs, ObjectMapper objectMapper
    ) {
        this.verificationUrl = verificationUrl == null ? "" : verificationUrl.trim();
        this.token = token == null ? "" : token.trim();
        this.runs = runs;
        this.objectMapper = objectMapper;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    @Scheduled(fixedDelayString = "${app.backup.verification-interval-ms:3600000}")
    public void verifyBackupAndRestore() {
        if (verificationUrl.isBlank()) {
            record("NOT_CONFIGURED", "No backup verification endpoint is configured.");
            return;
        }
        try {
            URI uri = URI.create(verificationUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getFragment() != null) {
                record("FAILED", "Backup verification endpoint must use HTTPS without user info or a fragment.");
                return;
            }
            HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20)).GET()
                .header("Accept", "application/json");
            if (!token.isBlank()) request.header("Authorization", "Bearer " + token);
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                record("FAILED", "Verification endpoint returned HTTP " + response.statusCode());
                return;
            }
            JsonNode body = objectMapper.readTree(response.body());
            boolean backup = body.path("backupVerified").asBoolean(false);
            boolean restore = body.path("restoreVerified").asBoolean(false);
            Instant checkedAt = body.hasNonNull("verifiedAt")
                ? OffsetDateTime.parse(body.get("verifiedAt").asText()).toInstant() : Instant.EPOCH;
            boolean fresh = !checkedAt.isBefore(Instant.now().minus(Duration.ofHours(24)))
                && !checkedAt.isAfter(Instant.now().plus(Duration.ofMinutes(5)));
            if (backup && restore && fresh) {
                record("VERIFIED", "Backup integrity and restore test passed.");
            } else {
                record("FAILED", "Backup/restore verification was incomplete, failed, or stale.");
            }
        } catch (Exception exception) {
            record("FAILED", "Backup verification endpoint could not be reached or returned invalid data.");
            LOGGER.warn("Backup disaster-recovery verification failed", exception);
        }
    }

    public List<BackupVerificationRun> recentRuns() {
        return runs.findTop20ByOrderByVerifiedAtDesc();
    }

    private void record(String status, String details) {
        runs.save(new BackupVerificationRun("CONFIGURED_ENDPOINT", status, Instant.now(), details));
        if (!"VERIFIED".equals(status)) LOGGER.warn("Backup DR verification status: {} ({})", status, details);
    }
}
