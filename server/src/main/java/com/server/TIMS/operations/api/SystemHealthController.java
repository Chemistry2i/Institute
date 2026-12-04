package com.server.TIMS.operations.api;

import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.documents.application.AntivirusScanner;
import com.server.TIMS.notifications.application.AfricaTalkingSmsSender;
import com.server.TIMS.notifications.application.EmailNotificationSender;
import com.server.TIMS.operations.domain.BackupVerificationRun;
import com.server.TIMS.operations.repository.BackupVerificationRunRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/administration/system-status")
public class SystemHealthController {
    private static final String DEFAULT_JWT_SECRET = "change-this-development-secret-to-a-256-bit-value";

    private final JdbcTemplate jdbc;
    private final DocumentStorageService documents;
    private final EmailNotificationSender emailSender;
    private final AfricaTalkingSmsSender smsSender;
    private final String jwtSecret;
    private final String databasePassword;
    private final String smtpPassword;
    private final boolean smtpAuthentication;
    private final String backupProvider;
    private final String backupVerificationUrl;
    private final BackupVerificationRunRepository backupRuns;
    private final AntivirusScanner antivirusScanner;

    public SystemHealthController(
        JdbcTemplate jdbc,
        DocumentStorageService documents,
        EmailNotificationSender emailSender,
        AfricaTalkingSmsSender smsSender,
        @Value("${app.security.jwt-secret}") String jwtSecret,
        @Value("${spring.datasource.password:}") String databasePassword,
        @Value("${spring.mail.password:}") String smtpPassword,
        @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuthentication,
        @Value("${app.backup.provider:}") String backupProvider,
        @Value("${app.backup.verification-url:}") String backupVerificationUrl,
        BackupVerificationRunRepository backupRuns,
        AntivirusScanner antivirusScanner
    ) {
        this.jdbc = jdbc;
        this.documents = documents;
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.jwtSecret = jwtSecret;
        this.databasePassword = databasePassword;
        this.smtpPassword = smtpPassword;
        this.smtpAuthentication = smtpAuthentication;
        this.backupProvider = backupProvider;
        this.backupVerificationUrl = backupVerificationUrl;
        this.backupRuns = backupRuns;
        this.antivirusScanner = antivirusScanner;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read')")
    public SystemStatus status() {
        List<Check> checks = new ArrayList<>();
        checks.add(databaseCheck());
        checks.add(storageCheck());
        checks.add(new Check("smtp", "SMTP configuration",
            emailSender.isConfigured() ? "CONFIGURED_NOT_TESTED" : "NOT_CONFIGURED",
            "Configuration only; no test email or connection attempt is performed."));
        checks.add(new Check("sms", "SMS integration",
            smsSender.isConfigured() ? "CONFIGURED_NOT_TESTED" : "NOT_CONFIGURED",
            "Configuration only; no provider request is performed."));
        checks.add(new Check("jwt-secret", "JWT signing secret",
            DEFAULT_JWT_SECRET.equals(jwtSecret) || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32
                ? "INSECURE_CONFIGURATION" : "CONFIGURED",
            "Secret values are never returned."));
        checks.add(new Check("database-credential", "Database credential",
            databasePassword.isBlank() ? "MISSING" : "CONFIGURED",
            "Secret values are never returned."));
        if (emailSender.isConfigured() && smtpAuthentication) {
            checks.add(new Check("smtp-credential", "SMTP credential",
                smtpPassword.isBlank() ? "MISSING" : "CONFIGURED",
                "Secret values are never returned."));
        }
        checks.add(antivirusScanner.isEnabled()
            ? new Check("antivirus", "Upload antivirus scanning", "CONFIGURED",
                "ClamAV scanning is enabled; service availability is checked for each upload.")
            : new Check("antivirus", "Upload antivirus scanning", "NOT_CONFIGURED",
                "Antivirus scanning is disabled; only file-type and content validation is active."));
        checks.add(backupCheck());

        String status = checks.stream().anyMatch(check -> "DOWN".equals(check.status()))
            ? "DOWN"
            : checks.stream().anyMatch(check -> !List.of("UP", "CONFIGURED").contains(check.status()))
                ? "DEGRADED" : "UP";
        return new SystemStatus(status, Instant.now(), checks);
    }

    private Check backupCheck() {
        if (backupVerificationUrl == null || backupVerificationUrl.isBlank()) {
            return new Check("backup", "Backup disaster recovery",
                backupProvider == null || backupProvider.isBlank() ? "NOT_CONFIGURED" : "CONFIGURED_NOT_TESTED",
                "Configure BACKUP_VERIFICATION_URL to verify backup freshness and restore readiness.");
        }
        BackupVerificationRun latest = backupRuns.findTop20ByOrderByVerifiedAtDesc().stream().findFirst().orElse(null);
        if (latest == null) {
            return new Check("backup", "Backup disaster recovery", "NOT_TESTED",
                "The configured verification endpoint has not reported a backup/restore test yet.");
        }
        boolean fresh = latest.getVerifiedAt().isAfter(Instant.now().minus(java.time.Duration.ofHours(24)));
        String status = fresh ? latest.getStatus() : "STALE";
        return new Check("backup", "Backup disaster recovery", status,
            fresh ? latest.getDetails() : "The last backup/restore verification is older than 24 hours.");
    }

    private Check databaseCheck() {
        try {
            Integer result = jdbc.queryForObject("SELECT 1", Integer.class);
            return new Check("database", "Database", Integer.valueOf(1).equals(result) ? "UP" : "DOWN",
                Integer.valueOf(1).equals(result) ? "Database query succeeded." : "Database query returned an unexpected result.");
        } catch (DataAccessException exception) {
            return new Check("database", "Database", "DOWN",
                "Database query failed (" + exception.getClass().getSimpleName() + ").");
        }
    }

    private Check storageCheck() {
        if (documents.isCloudinaryConfigured()) {
            return new Check("document-storage", "Document storage", "CONFIGURED_NOT_TESTED",
                "Cloud storage credentials are present; provider connectivity is not tested.");
        }
        try {
            var root = documents.resolveRoot();
            boolean writable = Files.isDirectory(root) && Files.isWritable(root);
            return new Check("document-storage", "Document storage", writable ? "UP" : "NOT_READY",
                writable ? "Legacy local document directory exists and is writable."
                    : "Legacy local document directory is missing or not writable.");
        } catch (SecurityException exception) {
            return new Check("document-storage", "Document storage", "NOT_READY",
                "The application cannot inspect the legacy local document directory.");
        }
    }

    public record SystemStatus(String status, Instant checkedAt, List<Check> checks) { }
    public record Check(String key, String label, String status, String detail) { }
}
