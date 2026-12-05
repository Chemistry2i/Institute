package com.server.TIMS.operations.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Component
public class RetentionDataLifecycle {
    public static final String AUDIT_EVENTS = "AUDIT_EVENTS";
    public static final String JOB_APPLICANT_PII = "JOB_APPLICANT_PII";
    public static final String NOTIFICATION_DELIVERIES = "NOTIFICATION_DELIVERIES";
    public static final String INTEGRATION_LOGS = "INTEGRATION_LOGS";

    private final JdbcTemplate jdbc;

    public RetentionDataLifecycle(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String requireSupportedResourceType(String resourceType) {
        String normalized = resourceType == null || resourceType.isBlank()
            ? AUDIT_EVENTS : resourceType.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of(AUDIT_EVENTS, JOB_APPLICANT_PII, NOTIFICATION_DELIVERIES, INTEGRATION_LOGS)
            .contains(normalized)) {
            throw new IllegalArgumentException("Unsupported retention resource type");
        }
        return normalized;
    }

    public long countCandidates(String resourceType, UUID institutionId, Instant cutoffAt,
                                com.server.TIMS.audit.repository.AuditEventRepository auditEvents) {
        return switch (requireSupportedResourceType(resourceType)) {
            case AUDIT_EVENTS -> auditEvents.countByInstitutionIdAndOccurredAtBefore(institutionId, cutoffAt);
            case JOB_APPLICANT_PII -> jdbc.queryForObject("""
                SELECT COUNT(*) FROM job_applicants
                WHERE institution_id = ? AND created_at < ? AND status IN ('REJECTED', 'WITHDRAWN')
                """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
            case NOTIFICATION_DELIVERIES -> jdbc.queryForObject("""
                SELECT COUNT(*) FROM notification_deliveries
                WHERE institution_id = ? AND created_at < ?
                  AND status IN ('SENT', 'DELIVERED', 'DEAD_LETTER')
                """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
            case INTEGRATION_LOGS -> jdbc.queryForObject("""
                SELECT COUNT(*) FROM integration_logs
                WHERE institution_id = ? AND occurred_at < ?
                """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
            default -> throw new IllegalStateException("Unsupported retention resource type");
        };
    }

    public long execute(String resourceType, UUID institutionId, Instant cutoffAt,
                        com.server.TIMS.audit.repository.AuditEventRepository auditEvents) {
        return switch (requireSupportedResourceType(resourceType)) {
            case AUDIT_EVENTS -> auditEvents.deleteByInstitutionIdAndOccurredAtBefore(institutionId, cutoffAt);
            case JOB_APPLICANT_PII -> jdbc.update("""
                UPDATE job_applicants
                SET full_name = 'Retained applicant',
                    email = CONCAT('retained-', id, '@anonymized.invalid'),
                    phone = NULL,
                    qualification = 'REDACTED',
                    interview_score = NULL
                WHERE institution_id = ? AND created_at < ? AND status IN ('REJECTED', 'WITHDRAWN')
                """, institutionId.toString(), Timestamp.from(cutoffAt));
            case NOTIFICATION_DELIVERIES -> jdbc.update("""
                DELETE FROM notification_deliveries
                WHERE institution_id = ? AND created_at < ?
                  AND status IN ('SENT', 'DELIVERED', 'DEAD_LETTER')
                """, institutionId.toString(), Timestamp.from(cutoffAt));
            case INTEGRATION_LOGS -> jdbc.update("""
                DELETE FROM integration_logs
                WHERE institution_id = ? AND occurred_at < ?
                """, institutionId.toString(), Timestamp.from(cutoffAt));
            default -> throw new IllegalStateException("Unsupported retention resource type");
        };
    }
}
