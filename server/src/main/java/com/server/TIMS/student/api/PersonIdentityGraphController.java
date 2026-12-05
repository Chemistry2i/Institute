package com.server.TIMS.student.api;

import com.server.TIMS.security.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/student/person-identity")
public class PersonIdentityGraphController {
    private final JdbcTemplate jdbc;

    public PersonIdentityGraphController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/{personId}")
    @PreAuthorize("hasAuthority('students:read')")
    public Map<String, Object> get(@PathVariable UUID personId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT * FROM person_identity_links WHERE institution_id=? AND person_id=?",
            institutionId.toString(), personId.toString());
        if (rows.isEmpty()) throw new IllegalArgumentException("Person identity link not found");
        return rows.getFirst();
    }

    @PostMapping("/{personId}/link")
    @PreAuthorize("hasAuthority('students:write')")
    public Map<String, Object> link(@PathVariable UUID personId,
                                    @RequestBody Map<String, Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO person_identity_links
              (id,institution_id,person_id,applicant_id,student_id,staff_account_id,alumni_id,status)
            VALUES (?,?,?,?,?,?,?,?)
            ON DUPLICATE KEY UPDATE
              applicant_id=COALESCE(VALUES(applicant_id),applicant_id),
              student_id=COALESCE(VALUES(student_id),student_id),
              staff_account_id=COALESCE(VALUES(staff_account_id),staff_account_id),
              alumni_id=COALESCE(VALUES(alumni_id),alumni_id),
              status=VALUES(status)
            """,
            id.toString(), institutionId.toString(), personId.toString(),
            value(request, "applicantId"), value(request, "studentId"),
            value(request, "staffAccountId"), value(request, "alumniId"),
            Objects.toString(request.getOrDefault("status", "ACTIVE")));
        return jdbc.queryForMap(
            "SELECT * FROM person_identity_links WHERE institution_id=? AND person_id=?",
            institutionId.toString(), personId.toString());
    }

    private String value(Map<String,Object> request, String key) {
        Object value = request.get(key);
        return value == null ? null : value.toString();
    }
}
