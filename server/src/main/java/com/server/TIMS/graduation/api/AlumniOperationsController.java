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
