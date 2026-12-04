package com.server.TIMS.internship.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.internship.api.InternshipSupervisorDtos;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InternshipSupervisorPortalService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public InternshipSupervisorPortalService(JdbcTemplate jdbc, ObjectMapper objectMapper, AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.audit = audit;
    }

    @Transactional
    public InternshipSupervisorDtos.LinkResponse issueLink(UUID placementId, int expiryDays) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        if (expiryDays < 1 || expiryDays > 90) throw new IllegalArgumentException("Supervisor link expiry must be 1-90 days");
        Map<String, Object> placement = jdbc.queryForMap("""
            select industry_supervisor_email, status from internship_placements
            where id = ? and institution_id = ? for update
            """, placementId.toString(), tenant.toString());
        String placementStatus = String.valueOf(placement.get("status"));
        if (!List.of("APPROVED", "ACTIVE", "COMPLETED").contains(placementStatus)) {
            throw new IllegalArgumentException("Supervisor access is available only for approved placements");
        }
        String email = placement.get("industry_supervisor_email") == null
            ? "" : String.valueOf(placement.get("industry_supervisor_email")).trim();
        if (email.isBlank()) throw new IllegalArgumentException("Placement has no industry supervisor email");
        String token = newToken();
        String tokenHash = hash(token);
        Instant expires = Instant.now().plus(expiryDays, ChronoUnit.DAYS);
        jdbc.update("""
            update internship_supervisor_tokens set revoked_at = current_timestamp
            where institution_id = ? and placement_id = ? and revoked_at is null
            """, tenant.toString(), placementId.toString());
        jdbc.update("""
            insert into internship_supervisor_tokens
              (id, institution_id, placement_id, token_hash, supervisor_email, expires_at, created_by)
            values (?, ?, ?, ?, ?, ?, ?)
            """, UUID.randomUUID().toString(), tenant.toString(), placementId.toString(),
            tokenHash, email, expires, actor.toString());
        audit.record(actor, "ISSUE_SUPERVISOR_LINK", "INTERNSHIP_PLACEMENT", placementId.toString(),
            "Time-limited external supervisor access issued");
        return new InternshipSupervisorDtos.LinkResponse(token, expires, "/internship/supervisor/placement");
    }

    @Transactional(readOnly = true)
    public List<InternshipSupervisorDtos.EmployerReviewResponse> employerReviews(UUID placementId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Integer exists = jdbc.queryForObject("""
            select count(*) from internship_placements where id = ? and institution_id = ?
            """, Integer.class, placementId.toString(), tenant.toString());
        if (exists == null || exists == 0) throw new IllegalArgumentException("Internship placement not found");
        return jdbc.query("""
            select id, placement_id, logbook_entry_id, supervisor_email, evaluation_type,
                   evaluation_json, submitted_at
            from internship_employer_reviews
            where institution_id = ? and placement_id = ? order by submitted_at desc
            """, (rs, rowNum) -> new InternshipSupervisorDtos.EmployerReviewResponse(
            UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("placement_id")),
            rs.getString("logbook_entry_id") == null ? null : UUID.fromString(rs.getString("logbook_entry_id")),
            rs.getString("supervisor_email"), rs.getString("evaluation_type"),
            rs.getString("evaluation_json"), rs.getTimestamp("submitted_at").toInstant()),
            tenant.toString(), placementId.toString());
    }

    @Transactional(readOnly = true)
    public InternshipSupervisorDtos.PlacementResponse placement(String bearerToken) {
        Map<String, Object> token = validToken(bearerToken);
        UUID tenant = uuid(token.get("institution_id"));
        UUID placementId = uuid(token.get("placement_id"));
        assertTokenMatchesPlacement(token);
        Map<String, Object> placement = jdbc.queryForMap("""
            select p.reference, p.position, p.starts_on, p.ends_on, p.status,
                   p.industry_supervisor_email, s.student_number, s.first_name, s.last_name
            from internship_placements p
            join students s on s.institution_id = p.institution_id and s.id = p.student_id
            where p.id = ? and p.institution_id = ?
            """, placementId.toString(), tenant.toString());
        if (!sameEmail(token.get("supervisor_email"), placement.get("industry_supervisor_email"))) {
            throw new AccessDeniedException("Supervisor authorization no longer matches the placement");
        }
        List<InternshipSupervisorDtos.LogbookResponse> entries = jdbc.query("""
            select id, work_date, activity_summary, learning_outcomes, hours, status, submitted_at
            from internship_logbook_entries where institution_id = ? and placement_id = ?
            order by work_date desc
            """, (rs, rowNum) -> new InternshipSupervisorDtos.LogbookResponse(
                UUID.fromString(rs.getString("id")), rs.getDate("work_date").toLocalDate(),
                rs.getString("activity_summary"), rs.getString("learning_outcomes"),
                rs.getBigDecimal("hours"), rs.getString("status"),
                rs.getTimestamp("submitted_at").toInstant()), tenant.toString(), placementId.toString());
        Object firstName = placement.get("first_name");
        Object lastName = placement.get("last_name");
        return new InternshipSupervisorDtos.PlacementResponse(placementId,
            String.valueOf(placement.get("reference")), String.valueOf(placement.get("position")),
            ((java.sql.Date) placement.get("starts_on")).toLocalDate(),
            ((java.sql.Date) placement.get("ends_on")).toLocalDate(),
            String.valueOf(placement.get("status")), String.valueOf(placement.get("student_number")),
            String.valueOf(firstName) + " " + String.valueOf(lastName), entries);
    }

    @Transactional
    public void signOffLogbook(String bearerToken, UUID entryId,
        InternshipSupervisorDtos.LogbookSignoffRequest request) {
        Map<String, Object> token = validToken(bearerToken);
        UUID tenant = uuid(token.get("institution_id"));
        UUID placementId = uuid(token.get("placement_id"));
        assertTokenMatchesPlacement(token);
        Map<String, Object> entry = jdbc.queryForMap("""
            select status from internship_logbook_entries
            where id = ? and institution_id = ? and placement_id = ? for update
            """, entryId.toString(), tenant.toString(), placementId.toString());
        if (!"SUBMITTED".equals(String.valueOf(entry.get("status")))) {
            throw new IllegalArgumentException("Only a submitted logbook entry can be signed off");
        }
        jdbc.update("""
            update internship_logbook_entries
            set status = 'REVIEWED', review_note = ?, reviewed_by = null, reviewed_at = current_timestamp
            where id = ? and institution_id = ? and placement_id = ? and status = 'SUBMITTED'
            """, request.reviewNote().trim(),
            entryId.toString(), tenant.toString(), placementId.toString());
        saveEmployerReview(tenant, placementId, entryId, String.valueOf(token.get("supervisor_email")),
            Map.of("reviewNote", request.reviewNote().trim()));
        audit.recordForInstitution(tenant, null, "EMPLOYER_SIGNOFF", "INTERNSHIP_LOGBOOK",
            entryId.toString(), "External placement supervisor signed off a logbook entry");
    }

    @Transactional
    public InternshipSupervisorDtos.EvaluationResponse submitEvaluation(String bearerToken,
        InternshipSupervisorDtos.EvaluationRequest request) {
        Map<String, Object> token = validToken(bearerToken);
        UUID tenant = uuid(token.get("institution_id"));
        UUID placementId = uuid(token.get("placement_id"));
        assertTokenMatchesPlacement(token);
        Integer prior = jdbc.queryForObject("""
            select count(*) from internship_employer_reviews
            where institution_id = ? and placement_id = ? and evaluation_type = 'FINAL'
            """, Integer.class, tenant.toString(), placementId.toString());
        if (prior != null && prior > 0) throw new IllegalArgumentException("Final placement evaluation has already been submitted");
        UUID reviewId = UUID.randomUUID();
        Instant now = Instant.now();
        String evaluation = json(Map.of("overallRating", request.overallRating(),
            "evaluation", request.evaluation().trim(), "strengths", clean(request.strengths()),
            "improvementAreas", clean(request.improvementAreas())));
        jdbc.update("""
            insert into internship_employer_reviews
              (id, institution_id, placement_id, supervisor_email, evaluation_type, review_slot,
               evaluation_json, submitted_at)
            values (?, ?, ?, ?, 'FINAL', 'FINAL', ?, ?)
            """, reviewId.toString(), tenant.toString(), placementId.toString(),
            String.valueOf(token.get("supervisor_email")), evaluation, now);
        audit.recordForInstitution(tenant, null, "EMPLOYER_EVALUATION", "INTERNSHIP_PLACEMENT",
            placementId.toString(), "External supervisor submitted the final placement evaluation");
        return new InternshipSupervisorDtos.EvaluationResponse(reviewId, now);
    }

    private Map<String, Object> validToken(String suppliedToken) {
        if (suppliedToken == null || suppliedToken.length() < 32 || suppliedToken.length() > 128) {
            throw new AccessDeniedException("Invalid or expired supervisor link");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("""
            select institution_id, placement_id, supervisor_email
            from internship_supervisor_tokens
            where token_hash = ? and revoked_at is null and expires_at > current_timestamp
            """, hash(suppliedToken));
        if (rows.size() != 1) throw new AccessDeniedException("Invalid or expired supervisor link");
        return rows.get(0);
    }

    private void saveEmployerReview(UUID tenant, UUID placementId, UUID entryId, String supervisorEmail,
                                    Map<String, Object> value) {
        jdbc.update("""
            insert into internship_employer_reviews
              (id, institution_id, placement_id, supervisor_email, logbook_entry_id,
               evaluation_type, review_slot, evaluation_json)
            values (?, ?, ?, ?, ?, 'LOGBOOK', ?, ?)
            """, UUID.randomUUID().toString(), tenant.toString(), placementId.toString(),
            supervisorEmail, entryId.toString(), "LOGBOOK:" + entryId, json(value));
    }

    private void assertTokenMatchesPlacement(Map<String, Object> token) {
        Integer matches = jdbc.queryForObject("""
            select count(*) from internship_placements
            where institution_id = ? and id = ? and lower(industry_supervisor_email) = lower(?)
              and status in ('APPROVED', 'ACTIVE', 'COMPLETED')
            """, Integer.class, token.get("institution_id"), token.get("placement_id"),
            token.get("supervisor_email"));
        if (matches == null || matches != 1) {
            throw new AccessDeniedException("Supervisor authorization no longer matches the placement");
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not encode employer evaluation", e);
        }
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not hash supervisor link", e);
        }
    }

    private boolean sameEmail(Object one, Object two) {
        return one != null && two != null && String.valueOf(one).equalsIgnoreCase(String.valueOf(two));
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private UUID uuid(Object value) {
        return UUID.fromString(String.valueOf(value));
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails tenantUser) {
            return tenantUser.getUserId();
        }
        throw new IllegalStateException("Authenticated tenant user is required");
    }
}
