package com.server.TIMS.operations.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Component
public class RetentionDataLifecycle {
    public static final String AUDIT_EVENTS = "AUDIT_EVENTS";
    public static final String JOB_APPLICANT_PII = "JOB_APPLICANT_PII";

    private final JdbcTemplate jdbc;

    public RetentionDataLifecycle(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String requireSupportedResourceType(String resourceType) {
        String normalized = resourceType == null || resourceType.isBlank()
            ? AUDIT_EVENTS : resourceType.trim().toUpperCase(java.util.Locale.ROOT);
        if (!AUDIT_EVENTS.equals(normalized) && !JOB_APPLICANT_PII.equals(normalized)) {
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
            default -> throw new IllegalStateException("Unsupported retention resource type");
        };
    }
}
