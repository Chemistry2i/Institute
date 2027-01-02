package com.server.TIMS.operations.application;

import com.server.TIMS.security.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dashboard breakdowns by programme, department and faculty for the
 * registration, examinations and graduation areas.
 */
@Service
public class DashboardBreakdownService {

    private final JdbcTemplate jdbc;

    public DashboardBreakdownService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record BreakdownRow(String key, String label, long count) {}
    public record BreakdownResponse(String area, List<BreakdownRow> byProgramme, List<BreakdownRow> byDepartment,
                                    List<BreakdownRow> byFaculty, long total) {}
    private record AcademicPeriodWindow(LocalDate startsOn, LocalDate endsOn) {}

    private static final String PROGRAMME_JOIN = """
        JOIN programmes p ON p.id = %s.programme_id AND p.institution_id = %s.institution_id
        LEFT JOIN academic_units d ON d.id = p.department_id AND d.institution_id = %s.institution_id
        LEFT JOIN academic_units f ON f.id = d.parent_unit_id AND f.institution_id = %s.institution_id
        """;

    @Transactional(readOnly = true)
    public BreakdownResponse breakdown(String area, UUID academicPeriodId) {
        String normalized = area == null ? "" : area.trim().toLowerCase();
        UUID tenant = TenantContext.requireInstitutionId();
        if (!List.of("registration", "examinations", "graduation").contains(normalized)) {
            throw new IllegalArgumentException(
                "Unsupported dashboard area: " + area + " (expected registration, examinations or graduation)");
        }
        AcademicPeriodWindow periodWindow = academicPeriodId == null ? null : academicPeriodWindow(tenant, academicPeriodId);
        List<Object> parameters = new ArrayList<>();
        parameters.add(tenant.toString());
        String studentAlias = "s";
        String from = switch (normalized) {
            case "registration" -> """
                FROM course_registrations cr
                JOIN students s ON s.id = cr.student_id AND s.institution_id = cr.institution_id
                """ + PROGRAMME_JOIN.formatted(studentAlias, studentAlias, studentAlias, studentAlias) + """
                WHERE cr.institution_id = ? AND cr.status = 'REGISTERED'
                """ + periodCondition("cr.academic_period_id", academicPeriodId, parameters);
            case "examinations" -> """
                FROM course_results r
                JOIN students s ON s.id = r.student_id AND s.institution_id = r.institution_id
                JOIN course_offerings o ON o.id = r.offering_id AND o.institution_id = r.institution_id
                """ + PROGRAMME_JOIN.formatted(studentAlias, studentAlias, studentAlias, studentAlias) + """
                WHERE r.institution_id = ? AND r.status = 'PUBLISHED'
                """ + periodCondition("o.academic_period_id", academicPeriodId, parameters);
            case "graduation" -> """
                FROM graduation_candidates g
                JOIN students s ON s.id = g.student_id AND s.institution_id = g.institution_id
                """ + PROGRAMME_JOIN.formatted(studentAlias, studentAlias, studentAlias, studentAlias) + """
                WHERE g.institution_id = ? AND g.graduated_at IS NOT NULL
                """;
            default -> throw new IllegalStateException("Validated dashboard area became unsupported");
        };
        if (normalized.equals("graduation") && periodWindow != null) {
            from += " AND DATE(g.graduated_at) BETWEEN ? AND ?";
            parameters.add(periodWindow.startsOn());
            parameters.add(periodWindow.endsOn());
        }
        List<BreakdownRow> byProgramme = queryRows(
            "SELECT COALESCE(p.id, 'unassigned') AS k, CONCAT(p.code, ' — ', p.name) AS label, COUNT(*) AS c "
                + from + " GROUP BY p.id, p.code, p.name ORDER BY c DESC", parameters.toArray());
        List<BreakdownRow> byDepartment = queryRows(
            "SELECT COALESCE(d.id, 'unassigned') AS k, COALESCE(d.name, 'Unassigned department') AS label, COUNT(*) AS c "
                + from + " GROUP BY d.id, d.name ORDER BY c DESC", parameters.toArray());
        List<BreakdownRow> byFaculty = queryRows(
            "SELECT COALESCE(f.id, 'unassigned') AS k, COALESCE(f.name, NULLIF(p.faculty, ''), 'Unassigned faculty') AS label, COUNT(*) AS c "
                + from + " GROUP BY f.id, f.name, p.faculty ORDER BY c DESC", parameters.toArray());
        long total = byProgramme.stream().mapToLong(BreakdownRow::count).sum();
        return new BreakdownResponse(normalized, byProgramme, byDepartment, byFaculty, total);
    }

    private String periodCondition(String column, UUID academicPeriodId, List<Object> parameters) {
        if (academicPeriodId == null) return "";
        parameters.add(academicPeriodId.toString());
        return " AND " + column + " = ?";
    }

    private AcademicPeriodWindow academicPeriodWindow(UUID tenant, UUID academicPeriodId) {
        return jdbc.query("""
                SELECT starts_on, ends_on
                FROM academic_periods
                WHERE institution_id = ? AND id = ?
                """,
                (resultSet, rowNumber) -> new AcademicPeriodWindow(
                    resultSet.getDate("starts_on").toLocalDate(),
                    resultSet.getDate("ends_on").toLocalDate()),
                tenant.toString(), academicPeriodId.toString())
            .stream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "Academic period is not available in the current institution"));
    }

    private List<BreakdownRow> queryRows(String sql, Object... parameters) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, parameters);
        return rows.stream()
            .map(row -> new BreakdownRow(
                String.valueOf(row.get("k")),
                String.valueOf(row.get("label")),
                ((Number) row.get("c")).longValue()))
            .toList();
    }
}
