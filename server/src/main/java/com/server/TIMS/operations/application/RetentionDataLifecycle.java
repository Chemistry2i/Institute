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
    public static final String ALUMNI_PII = "ALUMNI_PII";
    public static final String WELFARE_CASE_NOTES = "WELFARE_CASE_NOTES";
    public static final String LTI_LAUNCHES = "LTI_LAUNCHES";

    private final JdbcTemplate jdbc;

    public RetentionDataLifecycle(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String requireSupportedResourceType(String resourceType) {
        String normalized = resourceType == null || resourceType.isBlank()
            ? AUDIT_EVENTS : resourceType.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of(AUDIT_EVENTS, JOB_APPLICANT_PII, NOTIFICATION_DELIVERIES, INTEGRATION_LOGS,
            ALUMNI_PII, WELFARE_CASE_NOTES, LTI_LAUNCHES)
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
            case ALUMNI_PII -> {
                Long enterprise = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM enterprise_alumni_profiles
                    WHERE institution_id = ? AND created_at < ? AND email IS NOT NULL
                    """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
                Long legacy = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM alumni_profiles
                    WHERE institution_id = ? AND created_at < ? AND preferred_email IS NOT NULL
                    """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
                yield (enterprise == null ? 0 : enterprise) + (legacy == null ? 0 : legacy);
            }
            case WELFARE_CASE_NOTES -> jdbc.queryForObject("""
                SELECT COUNT(*) FROM welfare_cases
                WHERE institution_id = ? AND created_at < ? AND status IN ('RESOLVED', 'CLOSED')
                  AND (internal_notes IS NOT NULL AND internal_notes <> '' OR student_description IS NOT NULL AND student_description <> '')
                """, Long.class, institutionId.toString(), Timestamp.from(cutoffAt));
            case LTI_LAUNCHES -> jdbc.queryForObject("""
                SELECT COUNT(*) FROM lti_launches
                WHERE institution_id = ? AND created_at < ?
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
            case ALUMNI_PII -> {
                int affected = 0;
                affected += jdbc.update("""
                    UPDATE enterprise_alumni_profiles
                    SET email = CONCAT('retained-', id, '@anonymized.invalid'),
                        phone = NULL,
                        employer = NULL,
                        job_title = NULL
                    WHERE institution_id = ? AND created_at < ? AND email IS NOT NULL
                    """, institutionId.toString(), Timestamp.from(cutoffAt));
                affected += jdbc.update("""
                    UPDATE alumni_profiles
                    SET preferred_email = CONCAT('retained-', id, '@anonymized.invalid'),
                        preferred_phone = NULL,
                        current_employer = NULL,
                        occupation = NULL,
                        engagement_notes = NULL,
                        linkedin_url = NULL
                    WHERE institution_id = ? AND created_at < ? AND preferred_email IS NOT NULL
                    """, institutionId.toString(), Timestamp.from(cutoffAt));
                yield affected;
            }
            case WELFARE_CASE_NOTES -> jdbc.update("""
                UPDATE welfare_cases
                SET internal_notes = '',
                    student_description = 'REDACTED',
                    resolution_note = NULL
                WHERE institution_id = ? AND created_at < ? AND status IN ('RESOLVED', 'CLOSED')
                """, institutionId.toString(), Timestamp.from(cutoffAt));
            case LTI_LAUNCHES -> jdbc.update("""
                DELETE FROM lti_launches
                WHERE institution_id = ? AND created_at < ?
                """, institutionId.toString(), Timestamp.from(cutoffAt));
            default -> throw new IllegalStateException("Unsupported retention resource type");
        };
    }
}
