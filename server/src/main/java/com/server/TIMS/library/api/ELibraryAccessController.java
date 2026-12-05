package com.server.TIMS.library.api;

import com.server.TIMS.security.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/library/repository/access")
public class ELibraryAccessController {
    private final JdbcTemplate jdbc;

    public ELibraryAccessController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/grants")
    @PreAuthorize("hasAuthority('library:write')")
    public Map<String,Object> grant(@RequestBody Map<String,Object> request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        UUID personId = UUID.fromString(required(request,"personId"));
        UUID repositoryItemId = request.get("repositoryItemId") == null
            ? null : UUID.fromString(request.get("repositoryItemId").toString());
        Instant expiresAt = request.get("expiresAt") == null ? null
            : Instant.parse(request.get("expiresAt").toString());
        jdbc.update("""
            INSERT INTO e_library_access_grants
              (id,institution_id,person_id,repository_item_id,grant_type,expires_at)
            VALUES (?,?,?,?,?,?)
            """, id.toString(), institutionId.toString(), personId.toString(),
            repositoryItemId == null ? null : repositoryItemId.toString(),
            Objects.toString(request.getOrDefault("grantType","PROXY_ACCESS")),
            expiresAt == null ? null : Timestamp.from(expiresAt));
        return jdbc.queryForMap("SELECT * FROM e_library_access_grants WHERE institution_id=? AND id=?",
            institutionId.toString(), id.toString());
    }

    @PostMapping("/grants/{grantId}/revoke")
    @PreAuthorize("hasAuthority('library:write')")
    public Map<String,Object> revoke(@PathVariable UUID grantId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        int updated = jdbc.update(
            "UPDATE e_library_access_grants SET revoked_at=CURRENT_TIMESTAMP WHERE institution_id=? AND id=?",
            institutionId.toString(), grantId.toString());
        if (updated != 1) throw new IllegalArgumentException("E-library access grant not found");
        return Map.of("id", grantId.toString(), "revoked", true);
    }

    private String required(Map<String,Object> request, String key) {
        Object value = request.get(key);
        if (value == null || value.toString().isBlank()) throw new IllegalArgumentException(key + " is required");
        return value.toString();
    }
}
