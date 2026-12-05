package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TableWorkspaceService {
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final UserAccountRepository users;

    private static final Set<String> SERVER_MANAGED_COLUMNS = Set.of(
        "id", "institution_id", "created_at", "updated_at", "issued_at", "approved_at",
        "resolved_at", "reviewed_at", "processed_at", "verified_at", "signed_at", "completed_at",
        "decided_at", "status",
        "created_by", "updated_by", "submitted_by", "assigned_by", "decided_by",
        "approved_by", "resolved_by", "reviewed_by", "processed_by", "issued_by",
        "verified_by", "signed_by", "sha256_hash", "verification_code", "deleted_at");
    private static final Set<String> INITIAL_STATUSES = Set.of(
        "PENDING", "DRAFT", "SUBMITTED", "OPEN", "SCHEDULED");
    private static final Set<String> ALLOWED_STATUSES = Set.of(
        "PENDING", "DRAFT", "SUBMITTED", "IN_REVIEW", "UNDER_REVIEW", "SCHEDULED",
        "IN_PROGRESS", "APPROVED", "REJECTED", "COMPLETED", "CANCELLED", "ACTIVE",
        "INACTIVE", "RESOLVED", "OPEN", "CLOSED", "MATCHED", "UNMATCHED", "PAID",
        "ISSUED", "OVERDUE", "ESCALATED", "DEFERRED", "RETURNED", "WITHDRAWN");

    public TableWorkspaceService(JdbcTemplate jdbc, AuditService audit, UserAccountRepository users) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> list(String table, Set<String> allowedTables) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        String orderBy = columnExists(table, "created_at") ? "created_at DESC" : "id DESC";
        return jdbc.queryForList("SELECT * FROM `" + table
            + "` WHERE institution_id = ? ORDER BY " + orderBy + " LIMIT 500",
            institutionId.toString());
    }

    @Transactional
    public Map<String,Object> create(String table, Set<String> allowedTables, Map<String,Object> request) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request == null || request.isEmpty()) {
            throw new IllegalArgumentException("A record payload is required");
        }
        if (request.size() > 100) {
            throw new IllegalArgumentException("A record may contain at most 100 fields");
        }
        UUID actorId = actorId(institutionId);
        Map<String,Object> values = new LinkedHashMap<>();
        values.put("id", UUID.randomUUID().toString());
        values.put("institution_id", institutionId.toString());
        for (Map.Entry<String,Object> entry : request.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.matches("[a-z][a-z0-9_]{0,63}")) {
                throw new IllegalArgumentException("Record field name is invalid");
            }
            if ("status".equals(key)) {
                String initialStatus = normalizeStatus(entry.getValue());
                if (!INITIAL_STATUSES.contains(initialStatus)) {
                    throw new IllegalArgumentException("New records must start in a pending, draft, submitted, open, or scheduled state");
                }
                if (!columnExists(table, key)) {
                    throw new IllegalArgumentException("This record type does not support status");
                }
                values.put(key, initialStatus);
                continue;
            }
            if (SERVER_MANAGED_COLUMNS.contains(key)) {
                throw new IllegalArgumentException("Field is managed by the system: " + key);
            }
            if (!columnExists(table, key)) {
                throw new IllegalArgumentException("Unknown field for this record type: " + key);
            }
            Object value = entry.getValue();
            if (value instanceof Map<?,?> || value instanceof Collection<?>) {
                throw new IllegalArgumentException("Nested record values are not supported");
            }
            values.put(key, value);
        }
        if (columnExists(table, "created_at") && !values.containsKey("created_at")) {
            values.put("created_at", Instant.now());
        }
        if (columnExists(table, "issued_at") && !values.containsKey("issued_at")) {
            values.put("issued_at", Instant.now());
        }
        setActorIfColumnExists(table, values, "created_by", actorId);
        setActorIfColumnExists(table, values, "submitted_by", actorId);
        setActorIfColumnExists(table, values, "assigned_by", actorId);
        setActorIfColumnExists(table, values, "decided_by", actorId);
        if (columnExists(table, "status") && !values.containsKey("status")) {
            values.put("status", "PENDING");
        }
        String columns = values.keySet().stream().map(key -> "`" + key + "`")
            .collect(Collectors.joining(", "));
        String placeholders = String.join(", ", Collections.nCopies(values.size(), "?"));
        jdbc.update("INSERT INTO `" + table + "` (" + columns + ") VALUES (" + placeholders + ")",
            values.values().toArray());
        audit.record(actorId, "CREATE", table.toUpperCase(Locale.ROOT),
            String.valueOf(values.get("id")), "Institutional record created");
        return jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ?", institutionId.toString(), values.get("id"));
    }

    @Transactional
    public Map<String,Object> updateStatus(String table, Set<String> allowedTables,
                                           UUID id, Map<String,Object> request) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!columnExists(table, "status")) {
            throw new IllegalArgumentException("This record type does not support status updates");
        }
        if (request == null) {
            throw new IllegalArgumentException("A status payload is required");
        }
        String status = normalizeStatus(request.get("status"));
        if (!ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Unsupported status");
        }
        UUID actorId = actorId(institutionId);
        StringBuilder updateSql = new StringBuilder("UPDATE `").append(table).append("` SET `status` = ?");
        List<Object> parameters = new ArrayList<>();
        parameters.add(status);
        if (columnExists(table, "updated_at")) {
            updateSql.append(", `updated_at` = ?");
            parameters.add(Instant.now());
        }
        setActorUpdate(table, updateSql, parameters, status, actorId);
        setStatusTimestamp(table, updateSql, parameters, status);
        updateSql.append(" WHERE institution_id = ? AND id = ?");
        parameters.add(institutionId.toString());
        parameters.add(id.toString());
        int updated = jdbc.update(updateSql.toString(), parameters.toArray());
        if (updated != 1) throw new IllegalArgumentException("Record not found");
        audit.record(actorId, "UPDATE_STATUS", table.toUpperCase(Locale.ROOT), id.toString(),
            "Status changed to " + status);
        return jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ?", institutionId.toString(), id.toString());
    }

    @Transactional(readOnly = true)
    public String exportCsv(String table, Set<String> allowedTables) {
        List<Map<String,Object>> rows = list(table, allowedTables);
        if (rows.isEmpty()) return "";
        List<String> columns = rows.getFirst().keySet().stream()
            .filter(key -> !"institution_id".equals(key)).toList();
        StringBuilder csv = new StringBuilder();
        csv.append(columns.stream().map(this::csv).collect(Collectors.joining(","))).append('\n');
        for (Map<String,Object> row : rows) {
            csv.append(columns.stream().map(column -> csv(row.get(column)))
                .collect(Collectors.joining(","))).append('\n');
        }
        return csv.toString();
    }

    private void requireTable(String table, Set<String> allowedTables) {
        if (table == null || !allowedTables.contains(table)) {
            throw new IllegalArgumentException("Unknown CHECK5 workspace table");
        }
    }

    private boolean columnExists(String table, String column) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
            """, Integer.class, table, column);
        return count != null && count > 0;
    }

    private UUID actorId(UUID institutionId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalStateException("Authenticated actor is required");
        }
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId)
            .orElseThrow(() -> new IllegalStateException("Authenticated account not found"));
    }

    private void setActorIfColumnExists(String table, Map<String,Object> values, String column, UUID actorId) {
        if (columnExists(table, column)) values.put(column, actorId.toString());
    }

    private void setActorUpdate(String table, StringBuilder sql, List<Object> parameters,
                                String status, UUID actorId) {
        String actorColumn = switch (status) {
            case "APPROVED" -> columnExists(table, "approved_by") ? "approved_by" : "decided_by";
            case "REJECTED" -> "decided_by";
            case "RESOLVED", "CLOSED", "COMPLETED" -> "resolved_by";
            case "IN_REVIEW", "UNDER_REVIEW" -> "reviewed_by";
            case "ISSUED" -> "issued_by";
            case "PAID" -> "processed_by";
            default -> "updated_by";
        };
        if (columnExists(table, actorColumn)) {
            sql.append(", `").append(actorColumn).append("` = ?");
            parameters.add(actorId.toString());
        } else if (columnExists(table, "updated_by")) {
            sql.append(", `updated_by` = ?");
            parameters.add(actorId.toString());
        }
    }

    private void setStatusTimestamp(String table, StringBuilder sql, List<Object> parameters, String status) {
        String timestampColumn = switch (status) {
            case "APPROVED" -> "approved_at";
            case "REJECTED" -> "decided_at";
            case "RESOLVED", "CLOSED" -> "resolved_at";
            case "COMPLETED" -> "completed_at";
            case "IN_REVIEW", "UNDER_REVIEW" -> "reviewed_at";
            case "ISSUED" -> "issued_at";
            case "PAID" -> "processed_at";
            default -> null;
        };
        if (timestampColumn != null && columnExists(table, timestampColumn)) {
            sql.append(", `").append(timestampColumn).append("` = ?");
            parameters.add(Instant.now());
        }
    }

    private String normalizeStatus(Object value) {
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("status is required");
        }
        String normalized = value.toString().trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{0,29}")) {
            throw new IllegalArgumentException("Status value is invalid");
        }
        return normalized;
    }

    private String csv(Object value) {
        if (value == null) return "";
        String text = String.valueOf(value);
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) text = "'" + text;
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
