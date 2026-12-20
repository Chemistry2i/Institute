package com.server.TIMS.graduation.api;

import com.server.TIMS.security.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/graduation/alumni-operations")
public class AlumniOperationsController {
    private final JdbcTemplate jdbc;

    public AlumniOperationsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/mentorships")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listMentorships() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_mentorship_requests WHERE institution_id=? ORDER BY created_at DESC",
            institutionId.toString());
    }

    @PostMapping("/mentorship/{id}/match")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String, Object> matchMentorship(@PathVariable UUID id, @RequestBody Map<String, Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String status = Objects.toString(request.getOrDefault("status", "MATCHED")).toUpperCase(Locale.ROOT);
        String alumniId = request.get("alumniId") == null ? null : request.get("alumniId").toString();
        if (alumniId != null && !alumniId.isBlank()) {
            jdbc.update("UPDATE alumni_mentorship_requests SET alumni_id=?, status=? WHERE institution_id=? AND id=?",
                alumniId, status, institutionId.toString(), id.toString());
        } else {
            jdbc.update("UPDATE alumni_mentorship_requests SET status=? WHERE institution_id=? AND id=?",
                status, institutionId.toString(), id.toString());
        }
        return jdbc.queryForMap("SELECT * FROM alumni_mentorship_requests WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @GetMapping("/mentors")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listOptedInMentors() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT id, student_id, employer, job_title, email, phone, graduation_year, programme_name FROM enterprise_alumni_profiles WHERE institution_id=? AND mentorship_opt_in = 1 ORDER BY graduation_year DESC",
            institutionId.toString());
    }

    @GetMapping("/donations")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listDonations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_donation_requests WHERE institution_id=? ORDER BY created_at DESC",
            institutionId.toString());
    }

    @GetMapping("/career-outcomes")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listCareerOutcomes() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_career_outcomes WHERE institution_id=? ORDER BY recorded_at DESC",
            institutionId.toString());
    }

    @PostMapping("/career-outcomes")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String, Object> createCareerOutcome(@RequestBody Map<String, Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO alumni_career_outcomes
              (id, institution_id, alumni_id, employment_status, employer_name, job_title, industry, salary_band, further_study_institution, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            id.toString(), institutionId.toString(), required(request, "alumniId"),
            required(request, "employmentStatus").toUpperCase(Locale.ROOT),
            Objects.toString(request.getOrDefault("employerName", ""), ""),
            Objects.toString(request.getOrDefault("jobTitle", ""), ""),
            Objects.toString(request.getOrDefault("industry", ""), ""),
            Objects.toString(request.getOrDefault("salaryBand", ""), ""),
            Objects.toString(request.getOrDefault("furtherStudyInstitution", ""), ""),
            Objects.toString(request.getOrDefault("notes", ""), ""));
        return jdbc.queryForMap("SELECT * FROM alumni_career_outcomes WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @GetMapping("/mentorships")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listMentorships() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_mentorship_requests WHERE institution_id=? ORDER BY created_at DESC",
            institutionId.toString());
    }

    @PostMapping("/mentorship/{id}/match")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String, Object> matchMentorship(@PathVariable UUID id, @RequestBody Map<String, Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String status = Objects.toString(request.getOrDefault("status", "MATCHED")).toUpperCase(Locale.ROOT);
        if (!List.of("PENDING", "MATCHED", "COMPLETED", "DECLINED").contains(status)) {
            throw new IllegalArgumentException("Invalid mentorship status");
        }
        String alumniId = request.get("alumniId") == null ? null : request.get("alumniId").toString();
        if (alumniId != null && !alumniId.isBlank()) {
            jdbc.update("UPDATE alumni_mentorship_requests SET alumni_id=?, status=? WHERE institution_id=? AND id=?",
                alumniId, status, institutionId.toString(), id.toString());
        } else {
            jdbc.update("UPDATE alumni_mentorship_requests SET status=? WHERE institution_id=? AND id=?",
                status, institutionId.toString(), id.toString());
        }
        return jdbc.queryForMap("SELECT * FROM alumni_mentorship_requests WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @GetMapping("/mentors")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listOptedInMentors() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT id, student_id, employer, job_title, email, phone, graduation_year, programme_name FROM enterprise_alumni_profiles WHERE institution_id=? AND mentorship_opt_in = 1 ORDER BY graduation_year DESC",
            institutionId.toString());
    }

    @GetMapping("/donations")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listDonations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_donation_requests WHERE institution_id=? ORDER BY created_at DESC",
            institutionId.toString());
    }

    @GetMapping("/career-outcomes")
    @PreAuthorize("hasAnyAuthority('graduation:alumni:manage','graduation:read','administration:manage')")
    public List<Map<String, Object>> listCareerOutcomes() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jdbc.queryForList(
            "SELECT * FROM alumni_career_outcomes WHERE institution_id=? ORDER BY recorded_at DESC",
            institutionId.toString());
    }

    @PostMapping("/career-outcomes")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String, Object> createCareerOutcome(@RequestBody Map<String, Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO alumni_career_outcomes
              (id, institution_id, alumni_id, employment_status, employer_name, job_title, industry, salary_band, further_study_institution, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            id.toString(), institutionId.toString(), required(request, "alumniId"),
            required(request, "employmentStatus").toUpperCase(Locale.ROOT),
            Objects.toString(request.getOrDefault("employerName", ""), ""),
            Objects.toString(request.getOrDefault("jobTitle", ""), ""),
            Objects.toString(request.getOrDefault("industry", ""), ""),
            Objects.toString(request.getOrDefault("salaryBand", ""), ""),
            Objects.toString(request.getOrDefault("furtherStudyInstitution", ""), ""),
            Objects.toString(request.getOrDefault("notes", ""), ""));
        return jdbc.queryForMap("SELECT * FROM alumni_career_outcomes WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @PostMapping("/mentorship")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String,Object> createMentorship(@RequestBody Map<String,Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO alumni_mentorship_requests
              (id,institution_id,alumni_id,student_id,request_type,status,message)
            VALUES (?,?,?,?,?,?,?)
            """, id.toString(), institutionId.toString(), required(request,"alumniId"),
            required(request,"studentId"), required(request,"requestType"),
            Objects.toString(request.getOrDefault("status","PENDING")),
            Objects.toString(request.getOrDefault("message","")));
        return jdbc.queryForMap("SELECT * FROM alumni_mentorship_requests WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @PostMapping("/donations")
    @PreAuthorize("hasAuthority('graduation:alumni:manage')")
    public Map<String,Object> createDonation(@RequestBody Map<String,Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        BigDecimal amount = new BigDecimal(required(request,"amount"));
        if (amount.signum() <= 0) throw new IllegalArgumentException("Donation amount must be positive");
        String purpose = required(request,"purpose");
        jdbc.update("""
            INSERT INTO alumni_donation_requests
              (id,institution_id,alumni_id,purpose,amount,currency,status,payment_reference)
            VALUES (?,?,?,?,?,?,?,?)
            """, id.toString(), institutionId.toString(), required(request,"alumniId"),
            required(request,"purpose"), amount,
            required(request,"currency").toUpperCase(Locale.ROOT),
            Objects.toString(request.getOrDefault("status","PENDING")),
            Objects.toString(request.getOrDefault("paymentReference",""), ""));
        String status = Objects.toString(request.getOrDefault("status","PENDING")).toUpperCase(Locale.ROOT);
        if (List.of("PAID","APPROVED","COMPLETED").contains(status)) {
            List<Map<String,Object>> alumniRows = jdbc.queryForList(
                "SELECT student_id FROM alumni_profiles WHERE institution_id=? AND id=?",
                institutionId.toString(), required(request,"alumniId"));
            if (!alumniRows.isEmpty() && alumniRows.getFirst().get("student_id") != null) {
                jdbc.update("""
                    INSERT INTO ledger_entries
                      (id,institution_id,student_id,currency,amount,entry_type,source_type,source_id,description)
                    VALUES (?,?,?,?,?,'CREDIT','ALUMNI_DONATION',?,?)
                    ON DUPLICATE KEY UPDATE amount=VALUES(amount)
                    """,
                    UUID.randomUUID().toString(), institutionId.toString(),
                    String.valueOf(alumniRows.getFirst().get("student_id")),
                    required(request,"currency").toUpperCase(Locale.ROOT), amount,
                    id.toString(), "Alumni donation pledge " + purpose);
            }
        }
        return jdbc.queryForMap("SELECT * FROM alumni_donation_requests WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    private String required(Map<String,Object> request, String key) {
        Object value = request.get(key);
        if (value == null || value.toString().isBlank()) throw new IllegalArgumentException(key + " is required");
        return value.toString();
    }
}
