package com.server.TIMS.examinations.api;

import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/examinations/venues")
public class ExamVenueController {
    private final JdbcTemplate jdbc;

    public ExamVenueController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record VenueRequest(@NotBlank @Size(max = 32) String code, @NotBlank @Size(max = 150) String name,
                               UUID campusId, @Size(max = 120) String building, @Min(1) int seatingCapacity) {}
    public record VenueResponse(UUID id, String code, String name, UUID campusId, String building,
                                int seatingCapacity, boolean active) {}

    @GetMapping
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<VenueResponse> list() {
        UUID inst = TenantContext.requireInstitutionId();
        return jdbc.query(
            "SELECT id, code, name, campus_id, building, seating_capacity, active FROM exam_venues WHERE institution_id = ? ORDER BY name ASC",
            (rs, rowNum) -> new VenueResponse(
                UUID.fromString(rs.getString("id")),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("campus_id") == null ? null : UUID.fromString(rs.getString("campus_id")),
                rs.getString("building"),
                rs.getInt("seating_capacity"),
                rs.getBoolean("active")),
            inst.toString());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('examinations:write')")
    @Transactional
    public VenueResponse create(@Valid @RequestBody VenueRequest request) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        jdbc.update(
            "INSERT INTO exam_venues (id, institution_id, code, name, campus_id, building, seating_capacity, active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?)",
            id.toString(), inst.toString(), request.code().trim().toUpperCase(), request.name().trim(),
            request.campusId() == null ? null : request.campusId().toString(),
            request.building() == null ? null : request.building().trim(),
            request.seatingCapacity(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(now));
        return new VenueResponse(id, request.code().trim().toUpperCase(), request.name().trim(),
            request.campusId(), request.building(), request.seatingCapacity(), true);
    }

    @PatchMapping("/{id}/toggle")
    @PreAuthorize("hasAuthority('examinations:write')")
    @Transactional
    public void toggle(@PathVariable UUID id) {
        UUID inst = TenantContext.requireInstitutionId();
        jdbc.update(
            "UPDATE exam_venues SET active = NOT active, updated_at = ? WHERE id = ? AND institution_id = ?",
            java.sql.Timestamp.from(Instant.now()), id.toString(), inst.toString());
    }
}
