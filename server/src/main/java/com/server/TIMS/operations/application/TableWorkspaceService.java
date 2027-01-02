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

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TableWorkspaceService {
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final UserAccountRepository users;

    private static final Set<String> SERVER_MANAGED_COLUMNS = Set.of(
        "id", "institution_id", "document_number", "verification_code", "sha256_hash",
        "created_at", "updated_at", "issued_at", "approved_at",
        "resolved_at", "reviewed_at", "processed_at", "verified_at", "signed_at", "completed_at",
        "decided_at", "recorded_at", "assigned_at", "returned_at", "paid_at", "closed_at", "status",
        "created_by", "updated_by", "submitted_by", "assigned_by", "decided_by", "approver_id",
        "approved_by", "resolved_by", "reviewed_by", "processed_by", "issued_by",
        "verified_by", "signed_by", "deleted_at");
    private static final Set<String> INITIAL_STATUSES = Set.of(
        "PENDING", "DRAFT", "SUBMITTED", "OPEN", "SCHEDULED");
    private static final Set<String> ALLOWED_STATUSES = Set.of(
        "PENDING", "DRAFT", "SUBMITTED", "IN_REVIEW", "UNDER_REVIEW", "SCHEDULED",
        "IN_PROGRESS", "APPROVED", "REJECTED", "COMPLETED", "CANCELLED", "ACTIVE",
        "INACTIVE", "RESOLVED", "OPEN", "CLOSED", "MATCHED", "UNMATCHED", "PAID",
        "ISSUED", "OVERDUE", "ESCALATED", "DEFERRED", "RETURNED", "WITHDRAWN",
        "FAILED", "NEEDS_REVISION", "PENDING_APPROVAL", "INVITED", "PRESENT", "ABSENT",
        "EXCUSED", "EXPIRED", "IN_SERVICE", "UNDER_REPAIR", "RETIRED", "REVOKED",
        "ACCEPTED", "LOST", "DAMAGED", "REISSUED");
    private static final Map<String, String> STATE_COLUMNS = Map.of(
        "research_ethics_approvals", "approval_status",
        "payroll_approvals", "decision",
        "meeting_attendees", "attendance_status");
    private static final Map<String, Map<String, Set<String>>> TABLE_TRANSITIONS = Map.ofEntries(
        Map.entry("payment_reconciliation_batches", transitions(
            "DRAFT", "PENDING,IN_PROGRESS,CANCELLED",
            "PENDING", "IN_PROGRESS,CANCELLED",
            "IN_PROGRESS", "COMPLETED,FAILED,NEEDS_REVISION",
            "NEEDS_REVISION", "IN_PROGRESS,CANCELLED")),
        Map.entry("payment_reconciliation_items", transitions(
            "PENDING", "MATCHED,UNMATCHED,CANCELLED",
            "UNMATCHED", "MATCHED,CANCELLED")),
        Map.entry("financial_adjustment_requests", transitions(
            "PENDING", "IN_REVIEW,CANCELLED",
            "IN_REVIEW", "APPROVED,REJECTED,NEEDS_REVISION",
            "NEEDS_REVISION", "PENDING,CANCELLED",
            "APPROVED", "COMPLETED,CANCELLED")),
        Map.entry("refund_transactions", transitions(
            "PENDING", "IN_PROGRESS,REJECTED,CANCELLED",
            "IN_PROGRESS", "PAID,FAILED",
            "FAILED", "IN_PROGRESS,CANCELLED")),
        Map.entry("payroll_periods", transitions(
            "DRAFT", "IN_PROGRESS,CANCELLED",
            "IN_PROGRESS", "PENDING_APPROVAL,CANCELLED",
            "PENDING_APPROVAL", "APPROVED,REJECTED",
            "REJECTED", "IN_PROGRESS,CANCELLED",
            "APPROVED", "COMPLETED,PAID")),
        Map.entry("payroll_approvals", transitions(
            "PENDING", "APPROVED,REJECTED")),
        Map.entry("research_ethics_approvals", transitions(
            "PENDING", "APPROVED,REJECTED",
            "APPROVED", "EXPIRED,REVOKED")),
        Map.entry("meeting_attendees", transitions(
            "INVITED", "PRESENT,ABSENT,EXCUSED",
            "ABSENT", "PRESENT,EXCUSED")),
        Map.entry("quality_assurance_findings", transitions(
            "PENDING", "IN_PROGRESS,ACCEPTED,REJECTED",
            "IN_PROGRESS", "RESOLVED,ESCALATED",
            "ESCALATED", "IN_PROGRESS,RESOLVED")),
        Map.entry("corrective_action_plans", transitions(
            "PENDING", "IN_PROGRESS,CANCELLED",
            "IN_PROGRESS", "COMPLETED,OVERDUE,ESCALATED",
            "OVERDUE", "IN_PROGRESS,COMPLETED,ESCALATED",
            "ESCALATED", "IN_PROGRESS,COMPLETED")),
        Map.entry("asset_assignments", transitions(
            "PENDING", "ACTIVE,CANCELLED",
            "ACTIVE", "RETURNED,LOST,DAMAGED",
            "DAMAGED", "ACTIVE,RETIRED")),
        Map.entry("examination_venues", transitions(
            "PENDING", "ACTIVE,INACTIVE",
            "ACTIVE", "INACTIVE,UNDER_REPAIR",
            "UNDER_REPAIR", "ACTIVE,INACTIVE",
            "INACTIVE", "ACTIVE,RETIRED")),
        Map.entry("integration_logs", transitions(
            "PENDING", "IN_PROGRESS,COMPLETED,FAILED",
            "IN_PROGRESS", "COMPLETED,FAILED",
            "FAILED", "IN_PROGRESS"))
    );
    private static final Map<String, ReferenceTarget> REFERENCE_TARGETS = referenceTargets();

    public record FieldDescriptor(String name, String label, String type, boolean required,
                                  Integer maxLength, Integer precision, Integer scale,
                                  List<String> options, boolean reference) {}
    public record ReferenceOption(String value, String label) {}
    public record TableSchema(String table, String stateColumn, String initialState,
                              List<String> allowedStatuses, Map<String,List<String>> transitions,
                              List<FieldDescriptor> fields) {}
    public record PageResult(List<Map<String,Object>> records, long total,
                             int page, int size, int totalPages) {}

    private record ColumnDefinition(String name, String dataType, String columnType, boolean nullable,
                                    Object defaultValue, Integer maxLength,
                                    Integer precision, Integer scale, String extra) {
        boolean required() {
            return !nullable && defaultValue == null
                && (extra == null || !extra.toLowerCase(Locale.ROOT).contains("auto_increment"));
        }
        boolean defaultValueIsPresent() { return defaultValue != null; }
    }

    private record ReferenceTarget(String table, String idColumn) {}

    private static Map<String, Set<String>> transitions(String... states) {
        Map<String, Set<String>> result = new HashMap<>();
        for (int index = 0; index < states.length; index += 2) {
            result.put(states[index], Set.of(states[index + 1].split(",")));
        }
        return Map.copyOf(result);
    }

    private static Map<String, ReferenceTarget> referenceTargets() {
        Map<String, ReferenceTarget> result = new HashMap<>();
        for (String table : List.of("course_exemptions", "results_remark_requests",
                "academic_improvement_plans", "discontinuation_records", "student_return_requests",
                "supplementary_examinations", "fee_assessment_documents", "student_invoice_documents",
                "payment_receipt_documents", "financial_statement_documents",
                "examination_permit_documents")) {
            result.put(table + ".student_id", new ReferenceTarget("students", "id"));
        }
        result.put("course_exemptions.proposed_course_unit_id", new ReferenceTarget("course_units", "id"));
        result.put("results_remark_requests.course_result_id", new ReferenceTarget("course_results", "id"));
        for (String table : List.of("academic_improvement_plans", "student_return_requests",
                "supplementary_examinations")) {
            String column = table.equals("student_return_requests") ? "intended_period_id" : "academic_period_id";
            result.put(table + "." + column, new ReferenceTarget("academic_periods", "id"));
        }
        result.put("supplementary_examinations.course_unit_id", new ReferenceTarget("course_units", "id"));
        result.put("supplementary_examinations.fee_assessment_id", new ReferenceTarget("student_fee_assessments", "id"));
        for (String table : List.of("disciplinary_evidence", "disciplinary_hearings", "disciplinary_decisions")) {
            result.put(table + ".disciplinary_case_id", new ReferenceTarget("student_disciplinary_cases", "id"));
        }
        for (String table : List.of("complaint_assignments", "complaint_resolutions")) {
            result.put(table + ".complaint_id", new ReferenceTarget("student_complaints", "id"));
        }
        result.put("payment_reconciliation_items.batch_id", new ReferenceTarget("payment_reconciliation_batches", "id"));
        result.put("payment_reconciliation_items.matched_payment_id", new ReferenceTarget("payment_receipts", "id"));
        result.put("financial_adjustment_requests.student_id", new ReferenceTarget("students", "id"));
        result.put("refund_transactions.refund_request_id", new ReferenceTarget("refund_requests", "id"));
        for (String table : List.of("budget_allocations", "budget_revisions")) {
            result.put(table + ".budget_id", new ReferenceTarget("institutional_budgets", "id"));
        }
        result.put("purchase_requests.requester_id", new ReferenceTarget("user_accounts", "id"));
        result.put("purchase_requests.department_id", new ReferenceTarget("academic_units", "id"));
        result.put("supplier_quotations.supplier_id", new ReferenceTarget("procurement_suppliers", "id"));
        result.put("supplier_quotations.purchase_request_id", new ReferenceTarget("purchase_requests", "id"));
        result.put("supplier_payments.supplier_id", new ReferenceTarget("procurement_suppliers", "id"));
        result.put("supplier_payments.supplier_invoice_id", new ReferenceTarget("procurement_supplier_invoices", "id"));
        result.put("payroll_records.payroll_period_id", new ReferenceTarget("payroll_periods", "id"));
        result.put("payroll_records.staff_id", new ReferenceTarget("staff_profiles", "account_id"));
        result.put("payroll_approvals.payroll_period_id", new ReferenceTarget("payroll_periods", "id"));
        result.put("payroll_approvals.approver_id", new ReferenceTarget("user_accounts", "id"));
        result.put("payslips.payroll_record_id", new ReferenceTarget("payroll_records", "id"));
        result.put("staff_promotion_requests.staff_id", new ReferenceTarget("staff_profiles", "account_id"));
        result.put("staff_training_requests.staff_id", new ReferenceTarget("staff_profiles", "account_id"));
        result.put("staff_training_records.staff_id", new ReferenceTarget("staff_profiles", "account_id"));
        result.put("staff_training_records.training_request_id", new ReferenceTarget("staff_training_requests", "id"));
        result.put("staff_transfer_requests.staff_id", new ReferenceTarget("staff_profiles", "account_id"));
        result.put("staff_transfer_requests.from_department_id", new ReferenceTarget("academic_units", "id"));
        result.put("staff_transfer_requests.to_department_id", new ReferenceTarget("academic_units", "id"));
        result.put("examination_paper_versions.examination_paper_id", new ReferenceTarget("examination_papers", "id"));
        result.put("examination_moderations.examination_paper_id", new ReferenceTarget("examination_papers", "id"));
        result.put("examination_venues.campus_id", new ReferenceTarget("campuses", "id"));
        result.put("invigilation_assignments.examination_timetable_id", new ReferenceTarget("examination_timetables", "id"));
        result.put("invigilation_reports.examination_timetable_id", new ReferenceTarget("examination_timetables", "id"));
        result.put("quality_assurance_findings.review_id", new ReferenceTarget("quality_assurance_reviews", "id"));
        result.put("corrective_action_plans.finding_id", new ReferenceTarget("quality_assurance_findings", "id"));
        result.put("accreditation_reviews.programme_id", new ReferenceTarget("programmes", "id"));
        for (String table : List.of("research_team_members", "research_supervisors",
                "research_ethics_approvals", "research_expenditure", "research_progress_reports")) {
            result.put(table + ".research_project_id", new ReferenceTarget("research_projects", "id"));
        }
        for (String table : List.of("admission_letters")) {
            result.put(table + ".application_id", new ReferenceTarget("admission_applications", "id"));
        }
        result.put("application_acknowledgements.applicant_id", new ReferenceTarget("person_identities", "id"));
        result.put("fee_assessment_documents.assessment_id", new ReferenceTarget("student_fee_assessments", "id"));
        result.put("student_invoice_documents.invoice_id", new ReferenceTarget("invoices", "id"));
        result.put("payment_receipt_documents.payment_id", new ReferenceTarget("payment_receipts", "id"));
        result.put("examination_permit_documents.permit_id", new ReferenceTarget("examination_permits", "id"));
        result.put("asset_assignments.asset_id", new ReferenceTarget("procurement_assets", "id"));
        result.put("asset_assignments.custodian_id", new ReferenceTarget("user_accounts", "id"));
        result.put("asset_assignments.department_id", new ReferenceTarget("academic_units", "id"));
        for (String table : List.of("meeting_agendas", "meeting_attendees", "meeting_minutes",
                "meeting_resolutions", "meeting_action_items")) {
            result.put(table + ".meeting_id", new ReferenceTarget("governance_meetings", "id"));
        }
        result.put("meeting_attendees.person_id", new ReferenceTarget("person_identities", "id"));
        result.put("policy_versions.policy_id", new ReferenceTarget("institutional_policies", "id"));
        result.put("risk_mitigation_actions.risk_register_id", new ReferenceTarget("academic_risk_registers", "id"));
        for (String table : List.of("disciplinary_hearings", "disciplinary_decisions",
                "complaint_assignments", "complaint_resolutions", "examination_moderations",
                "invigilation_assignments", "invigilation_reports", "quality_assurance_reviews",
                "corrective_action_plans", "research_proposals", "research_team_members",
                "research_supervisors", "meeting_agendas", "meeting_minutes", "meeting_action_items",
                "risk_mitigation_actions", "compliance_reviews", "audit_findings")) {
            for (String column : List.of("chairperson_id", "decided_by", "assignee_id", "assigned_by",
                    "resolved_by", "moderator_id", "staff_id", "invigilator_id", "reviewer_id",
                    "responsible_officer_id", "principal_investigator_id", "supervisor_id",
                    "presenter_id", "approved_by")) {
                if (columnExistsInSchema(table, column)) {
                    result.put(table + "." + column, new ReferenceTarget("user_accounts", "id"));
                }
            }
        }
        return Map.copyOf(result);
    }

    private static boolean columnExistsInSchema(String table, String column) {
        return switch (table + "." + column) {
            case "disciplinary_hearings.chairperson_id", "disciplinary_decisions.decided_by",
                 "complaint_assignments.assignee_id", "complaint_assignments.assigned_by",
                 "complaint_resolutions.resolved_by", "examination_moderations.moderator_id",
                 "invigilation_assignments.staff_id", "invigilation_reports.invigilator_id",
                 "quality_assurance_reviews.reviewer_id", "corrective_action_plans.responsible_officer_id",
                 "research_proposals.principal_investigator_id", "research_team_members.staff_id",
                 "research_supervisors.supervisor_id", "meeting_agendas.presenter_id",
                 "meeting_minutes.approved_by", "meeting_action_items.responsible_officer_id",
                 "risk_mitigation_actions.responsible_officer_id", "compliance_reviews.reviewer_id",
                 "audit_findings.responsible_officer_id" -> true;
            default -> false;
        };
    }

    public TableWorkspaceService(JdbcTemplate jdbc, AuditService audit, UserAccountRepository users) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public TableSchema describeSchema(String table, Set<String> allowedTables) {
        requireTable(table, allowedTables);
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        Map<String, ReferenceTarget> references = relationshipTargets(table);
        String stateColumn = stateColumn(table, columns);
        List<FieldDescriptor> fields = columns.values().stream()
            .filter(column -> !SERVER_MANAGED_COLUMNS.contains(column.name()))
            .filter(column -> !"id".equals(column.name()) && !"institution_id".equals(column.name()))
            .filter(column -> !column.name().equals(stateColumn))
            .map(column -> {
                List<String> options = enumOptions(column);
                boolean reference = references.containsKey(column.name());
                return new FieldDescriptor(column.name(), humanize(column.name()),
                    reference ? "reference" : options.isEmpty() ? fieldType(column) : "select", column.required(),
                    column.maxLength(), column.precision(), column.scale(), options, reference);
            })
            .toList();
        return new TableSchema(table, stateColumn,
            stateColumn == null ? null : initialState(table, stateColumn),
            stateColumn == null ? List.of() : allowedStatuses(table, stateColumn),
            stateColumn == null ? Map.of() : transitionOptions(table), fields);
    }

    @Transactional(readOnly = true)
    public List<ReferenceOption> referenceOptions(String table, String field, String search,
                                                  Set<String> allowedTables) {
        requireSearchLength(search);
        requireTable(table, allowedTables);
        ReferenceTarget target = relationshipTargets(table).get(field);
        if (target == null) throw new IllegalArgumentException("This field has no searchable relationship");
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, ColumnDefinition> targetColumns = columnDefinitions(target.table());
        List<String> labelColumns = targetColumns.values().stream()
            .filter(column -> Set.of("char", "varchar", "tinytext", "text", "mediumtext",
                "longtext", "enum", "set").contains(column.dataType().toLowerCase(Locale.ROOT)))
            .map(ColumnDefinition::name)
            .filter(name -> !Set.of("institution_id", "body", "description", "notes", "content",
                "document_url", "storage_url").contains(name))
            .sorted(Comparator.comparingInt(this::referenceLabelPriority))
            .limit(3)
            .toList();
        String labelExpression = labelColumns.isEmpty()
            ? "CAST(`" + target.idColumn() + "` AS CHAR)"
            : "CONCAT_WS(' · ', " + labelColumns.stream()
                .map(column -> "NULLIF(CAST(`" + column + "` AS CHAR), '')")
                .collect(Collectors.joining(", ")) + ")";
        String query = search == null ? "" : search.trim();
        String pattern = "%" + query.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = "SELECT CAST(`" + target.idColumn() + "` AS CHAR) AS value, "
            + labelExpression + " AS label FROM `" + target.table()
            + "` WHERE institution_id = ? AND (CAST(`" + target.idColumn()
            + "` AS CHAR) = ? OR " + labelExpression
            + " LIKE ? ESCAPE '!') ORDER BY label LIMIT 25";
        return jdbc.query(sql, (result, rowNumber) ->
            new ReferenceOption(result.getString("value"), result.getString("label")),
            institutionId.toString(), query, pattern);
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> list(String table, Set<String> allowedTables) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        String orderBy = columns.containsKey("created_at") ? "created_at DESC" : "id DESC";
        return jdbc.queryForList("SELECT * FROM `" + table
            + "` WHERE institution_id = ? ORDER BY " + orderBy + " LIMIT 500",
            institutionId.toString());
    }

    @Transactional(readOnly = true)
    public PageResult search(String table, Set<String> allowedTables, String search, String status,
                             String sortBy, String sortDirection, int requestedPage, int requestedSize) {
        requireSearchLength(search);
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        String stateColumn = stateColumn(table, columns);
        String selectedSort = sortBy == null || sortBy.isBlank()
            ? columns.containsKey("created_at") ? "created_at" : "id"
            : sortBy.trim();
        if (!columns.containsKey(selectedSort)) {
            throw new IllegalArgumentException("The selected sort field is unavailable");
        }
        String direction = sortDirection == null || sortDirection.isBlank()
            ? "DESC" : sortDirection.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ASC", "DESC").contains(direction)) {
            throw new IllegalArgumentException("Sort direction must be ASC or DESC");
        }

        List<String> predicates = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();
        predicates.add("institution_id = ?");
        parameters.add(institutionId.toString());
        if (search != null && !search.isBlank()) {
            List<String> searchable = columns.values().stream()
                .filter(column -> Set.of("char", "varchar", "tinytext", "text", "mediumtext",
                    "longtext", "enum", "set").contains(column.dataType().toLowerCase(Locale.ROOT)))
                .map(column -> "LOWER(CAST(`" + column.name() + "` AS CHAR)) LIKE ? ESCAPE '!'")
                .toList();
            if (!searchable.isEmpty()) {
                predicates.add("(" + String.join(" OR ", searchable) + ")");
                String normalizedSearch = search.trim().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                String pattern = "%" + normalizedSearch + "%";
                for (int index = 0; index < searchable.size(); index++) parameters.add(pattern);
            }
        }
        if (status != null && !status.isBlank()) {
            if (stateColumn == null) {
                throw new IllegalArgumentException("This record type does not support a status filter");
            }
            String normalizedStatus = normalizeStatus(status);
            if (!allowedStatuses(table, stateColumn).contains(normalizedStatus)) {
                throw new IllegalArgumentException("The selected status is not valid for this record type");
            }
            predicates.add("`" + stateColumn + "` = ?");
            parameters.add(normalizedStatus);
        }

        String whereClause = String.join(" AND ", predicates);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM `" + table + "` WHERE " + whereClause,
            Long.class, parameters.toArray());
        int size = Math.max(1, Math.min(requestedSize, 100));
        long count = total == null ? 0 : total;
        int totalPages = (int) Math.ceil(count / (double) size);
        int page = Math.max(0, Math.min(requestedPage, Math.max(totalPages - 1, 0)));
        long offset = (long) page * size;
        List<Object> pageParameters = new ArrayList<>(parameters);
        pageParameters.add(size);
        pageParameters.add(offset);
        List<Map<String,Object>> records = jdbc.queryForList(
            "SELECT * FROM `" + table + "` WHERE " + whereClause
                + " ORDER BY `" + selectedSort + "` " + direction + ", `id` DESC LIMIT ? OFFSET ?",
            pageParameters.toArray());
        return new PageResult(records, count, page, size, totalPages);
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
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        String stateColumn = stateColumn(table, columns);
        Map<String,Object> values = new LinkedHashMap<>();
        for (Map.Entry<String,Object> entry : request.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.matches("[a-z][a-z0-9_]{0,63}")) {
                throw new IllegalArgumentException("Record field name is invalid");
            }
            if (SERVER_MANAGED_COLUMNS.contains(key) || "id".equals(key) || "institution_id".equals(key)) {
                throw new IllegalArgumentException("Field is managed by the system: " + key);
            }
            ColumnDefinition column = columns.get(key);
            if (column == null) {
                throw new IllegalArgumentException("Unknown field for this record type: " + key);
            }
            if (key.equals(stateColumn)) {
                String initialStatus = normalizeStatus(entry.getValue());
                if (!initialStates(table, stateColumn).contains(initialStatus)) {
                    throw new IllegalArgumentException("New records for this workflow must start in an allowed initial state");
                }
                values.put(key, initialStatus);
                continue;
            }
            values.put(key, validateValue(column, entry.getValue()));
        }
        if (stateColumn != null && !values.containsKey(stateColumn)
            && !columns.get(stateColumn).defaultValueIsPresent()) {
            values.put(stateColumn, initialState(table, stateColumn));
        }
        UUID actorId = actorId(institutionId);
        values.put("id", UUID.randomUUID().toString());
        values.put("institution_id", institutionId.toString());
        setTimestampIfRequired(columns, values, "created_at");
        setTimestampIfRequired(columns, values, "issued_at");
        setActorIfColumnExists(columns, values, "created_by", actorId);
        setActorIfColumnExists(columns, values, "submitted_by", actorId);
        setActorIfColumnExists(columns, values, "assigned_by", actorId);
        setActorIfColumnExists(columns, values, "decided_by", actorId);
        setActorIfColumnExists(columns, values, "approver_id", actorId);
        if (columns.containsKey("document_number")) {
            values.put("document_number", documentNumber(table));
        }
        if (columns.containsKey("verification_code")) {
            values.put("verification_code", UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT));
        }
        validateRequiredColumns(table, columns, values);
        validateRelationships(table, values, institutionId);
        validateBusinessRules(table, values);
        if ("payroll_approvals".equals(table) && values.containsKey("decision")
            && !"PENDING".equals(values.get("decision"))) {
            values.put("decided_at", Instant.now());
        }
        String columnsClause = values.keySet().stream().map(key -> "`" + key + "`")
            .collect(Collectors.joining(", "));
        String placeholders = String.join(", ", Collections.nCopies(values.size(), "?"));
        jdbc.update("INSERT INTO `" + table + "` (" + columnsClause + ") VALUES (" + placeholders + ")",
            values.values().toArray());
        audit.record(actorId, "CREATE", table.toUpperCase(Locale.ROOT),
            String.valueOf(values.get("id")), "Institutional record created");
        return jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ?", institutionId.toString(), values.get("id"));
    }

    @Transactional
    public Map<String,Object> update(String table, Set<String> allowedTables, UUID id,
                                    Map<String,Object> request) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request == null || request.isEmpty() || request.size() > 100) {
            throw new IllegalArgumentException("Provide between 1 and 100 record fields to update");
        }
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        String stateColumn = stateColumn(table, columns);
        Map<String,Object> current = jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ? FOR UPDATE",
            institutionId.toString(), id.toString());
        Map<String,Object> values = new LinkedHashMap<>();
        for (Map.Entry<String,Object> entry : request.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.matches("[a-z][a-z0-9_]{0,63}")) {
                throw new IllegalArgumentException("Record field name is invalid");
            }
            if (SERVER_MANAGED_COLUMNS.contains(key) || "id".equals(key) || "institution_id".equals(key)
                || key.equals(stateColumn)) {
                throw new IllegalArgumentException("Field is managed by the system: " + key);
            }
            ColumnDefinition column = columns.get(key);
            if (column == null) throw new IllegalArgumentException("Unknown field for this record type: " + key);
            values.put(key, validateValue(column, entry.getValue()));
        }
        if (values.isEmpty()) throw new IllegalArgumentException("No editable fields were provided");
        Map<String,Object> merged = new LinkedHashMap<>(current);
        merged.putAll(values);
        validateRequiredColumns(table, columns, merged);
        validateRelationships(table, merged, institutionId);
        validateBusinessRules(table, merged);

        StringBuilder sql = new StringBuilder("UPDATE `").append(table).append("` SET ");
        List<Object> parameters = new ArrayList<>();
        List<String> assignments = new ArrayList<>();
        for (Map.Entry<String,Object> entry : values.entrySet()) {
            assignments.add("`" + entry.getKey() + "` = ?");
            parameters.add(entry.getValue());
        }
        if (columns.containsKey("updated_at")) {
            assignments.add("`updated_at` = ?");
            parameters.add(Instant.now());
        }
        UUID actorId = actorId(institutionId);
        if (columns.containsKey("updated_by")) {
            assignments.add("`updated_by` = ?");
            parameters.add(actorId.toString());
        }
        sql.append(String.join(", ", assignments)).append(" WHERE institution_id = ? AND id = ?");
        parameters.add(institutionId.toString());
        parameters.add(id.toString());
        if (jdbc.update(sql.toString(), parameters.toArray()) != 1) {
            throw new IllegalArgumentException("Record not found");
        }
        Map<String,Object> updated = jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ?", institutionId.toString(), id.toString());
        Map<String,Object> before = new LinkedHashMap<>();
        Map<String,Object> after = new LinkedHashMap<>();
        for (String field : values.keySet()) {
            before.put(field, valueIgnoreCase(current, field));
            after.put(field, valueIgnoreCase(updated, field));
        }
        audit.recordChanges(actorId, "UPDATE", table.toUpperCase(Locale.ROOT), id.toString(),
            "Institutional record updated", before, after);
        return updated;
    }

    @Transactional
    public Map<String,Object> updateStatus(String table, Set<String> allowedTables,
                                           UUID id, Map<String,Object> request) {
        requireTable(table, allowedTables);
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, ColumnDefinition> columns = columnDefinitions(table);
        String stateColumn = stateColumn(table, columns);
        if (stateColumn == null) {
            throw new IllegalArgumentException("This record type does not support status updates");
        }
        if (request == null || request.size() != 1 || !request.containsKey("status")) {
            throw new IllegalArgumentException("A status payload with only the target status is required");
        }
        String status = normalizeStatus(request.get("status"));
        if (!allowedStatuses(table, stateColumn).contains(status)) {
            throw new IllegalArgumentException("This workflow does not support the requested status");
        }
        UUID actorId = actorId(institutionId);
        Map<String,Object> current = jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ? FOR UPDATE",
            institutionId.toString(), id.toString());
        Object currentValue = valueIgnoreCase(current, stateColumn);
        if (currentValue == null) throw new IllegalStateException("Workflow record has no current state");
        String currentStatus = normalizeStatus(currentValue);
        if (!isTransitionAllowed(table, currentStatus, status)) {
            throw new IllegalArgumentException("Workflow transition from " + currentStatus + " to "
                + status + " is not allowed");
        }
        validateStatusBusinessRules(table, current, status, institutionId);
        if (Set.of("APPROVED", "PAID", "ISSUED").contains(status)
            && (actorMatches(current, actorId, "created_by", "submitted_by", "requested_by")
                || ("payroll_approvals".equals(table) && actorMatches(current, actorId, "approver_id"))
                || isOriginalCreator(table, id, institutionId, actorId))) {
            throw new IllegalArgumentException("The record requester cannot approve or finalize their own request");
        }

        StringBuilder updateSql = new StringBuilder("UPDATE `").append(table)
            .append("` SET `").append(stateColumn).append("` = ?");
        List<Object> parameters = new ArrayList<>();
        parameters.add(status);
        if (columns.containsKey("updated_at")) {
            updateSql.append(", `updated_at` = ?");
            parameters.add(Instant.now());
        }
        setActorUpdate(columns, updateSql, parameters, status, actorId);
        setStatusTimestamp(columns, updateSql, parameters, status);
        updateSql.append(" WHERE institution_id = ? AND id = ?");
        parameters.add(institutionId.toString());
        parameters.add(id.toString());
        updateSql.append(" AND `").append(stateColumn).append("` = ?");
        parameters.add(currentValue);
        int updated = jdbc.update(updateSql.toString(), parameters.toArray());
        if (updated != 1) throw new IllegalArgumentException("Record not found");
        Map<String,Object> updatedRecord = jdbc.queryForMap("SELECT * FROM `" + table
            + "` WHERE institution_id = ? AND id = ?", institutionId.toString(), id.toString());
        audit.recordChanges(actorId, "UPDATE_STATUS", table.toUpperCase(Locale.ROOT), id.toString(),
            "Workflow state changed", AuditService.snapshot(stateColumn, currentValue),
            AuditService.snapshot(stateColumn, valueIgnoreCase(updatedRecord, stateColumn)));
        return updatedRecord;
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

    private Map<String, ColumnDefinition> columnDefinitions(String table) {
        List<Map<String,Object>> rows = jdbc.queryForList("""
            SELECT column_name, data_type, column_type, is_nullable, column_default,
                   character_maximum_length, numeric_precision, numeric_scale, extra
            FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = ?
            ORDER BY ordinal_position
            """, table);
        Map<String, ColumnDefinition> columns = new LinkedHashMap<>();
        for (Map<String,Object> row : rows) {
            String name = metadataString(row, "column_name");
            if (name == null) continue;
            columns.put(name, new ColumnDefinition(name, metadataString(row, "data_type"),
                metadataString(row, "column_type"),
                "YES".equalsIgnoreCase(metadataString(row, "is_nullable")),
                metadataValue(row, "column_default"),
                metadataInteger(row, "character_maximum_length"),
                metadataInteger(row, "numeric_precision"),
                metadataInteger(row, "numeric_scale"), metadataString(row, "extra")));
        }
        if (columns.isEmpty()) throw new IllegalArgumentException("CHECK5 table schema is unavailable");
        return columns;
    }

    private String stateColumn(String table, Map<String, ColumnDefinition> columns) {
        String configured = STATE_COLUMNS.get(table);
        if (configured != null) {
            if (!columns.containsKey(configured)) {
                throw new IllegalStateException("Configured workflow state column is missing for " + table);
            }
            return configured;
        }
        return columns.containsKey("status") ? "status" : null;
    }

    private String initialState(String table, String stateColumn) {
        if ("meeting_attendees".equals(table)) return "INVITED";
        if ("payroll_periods".equals(table)) return "DRAFT";
        return "PENDING";
    }

    private Set<String> initialStates(String table, String stateColumn) {
        if ("meeting_attendees".equals(table)) return Set.of("INVITED");
        if ("payroll_periods".equals(table)) return Set.of("DRAFT");
        if ("payroll_approvals".equals(table) || "research_ethics_approvals".equals(table)) {
            return Set.of("PENDING");
        }
        return INITIAL_STATUSES;
    }

    private List<String> allowedStatuses(String table, String stateColumn) {
        Map<String, Set<String>> transitions = TABLE_TRANSITIONS.getOrDefault(table, defaultTransitions());
        Set<String> statuses = new TreeSet<>(initialStates(table, stateColumn));
        transitions.forEach((current, next) -> {
            statuses.add(current);
            statuses.addAll(next);
        });
        statuses.retainAll(ALLOWED_STATUSES);
        return List.copyOf(statuses);
    }

    static boolean isTransitionAllowed(String table, String currentStatus, String targetStatus) {
        return TABLE_TRANSITIONS.getOrDefault(table, DEFAULT_TRANSITIONS)
            .getOrDefault(currentStatus, Set.of()).contains(targetStatus);
    }

    private Map<String,List<String>> transitionOptions(String table) {
        Map<String, Set<String>> transitions = TABLE_TRANSITIONS.getOrDefault(table, defaultTransitions());
        return transitions.entrySet().stream().collect(Collectors.toUnmodifiableMap(
            Map.Entry::getKey, entry -> entry.getValue().stream().sorted().toList()));
    }

    private Map<String, Set<String>> defaultTransitions() {
        return DEFAULT_TRANSITIONS;
    }

    private static final Map<String, Set<String>> DEFAULT_TRANSITIONS = transitions(
        "DRAFT", "SUBMITTED,CANCELLED",
        "PENDING", "IN_REVIEW,UNDER_REVIEW,SCHEDULED,OPEN,CANCELLED,IN_PROGRESS,MATCHED,UNMATCHED,ACTIVE,DEFERRED,ESCALATED",
        "SUBMITTED", "IN_REVIEW,UNDER_REVIEW,RETURNED,CANCELLED",
        "IN_REVIEW", "APPROVED,REJECTED,NEEDS_REVISION,CANCELLED",
        "UNDER_REVIEW", "APPROVED,REJECTED,NEEDS_REVISION,CANCELLED",
        "NEEDS_REVISION", "DRAFT,SUBMITTED,IN_PROGRESS,CANCELLED",
        "SCHEDULED", "IN_PROGRESS,COMPLETED,CANCELLED",
        "OPEN", "IN_PROGRESS,RESOLVED,CLOSED,ESCALATED",
        "IN_PROGRESS", "COMPLETED,RESOLVED,CLOSED,OVERDUE,ESCALATED,FAILED,CANCELLED,ACTIVE",
        "OVERDUE", "IN_PROGRESS,COMPLETED,ESCALATED,CANCELLED",
        "ESCALATED", "IN_PROGRESS,RESOLVED,CLOSED,COMPLETED",
        "DEFERRED", "PENDING,IN_PROGRESS,CANCELLED",
        "UNMATCHED", "MATCHED,CANCELLED",
        "APPROVED", "COMPLETED,ISSUED,ACTIVE,PAID,IN_PROGRESS,CANCELLED",
        "ACTIVE", "INACTIVE,COMPLETED,CANCELLED,RETURNED,REVOKED",
        "INACTIVE", "ACTIVE,REVOKED",
        "MATCHED", "COMPLETED",
        "FAILED", "IN_PROGRESS,CANCELLED",
        "RETURNED", "COMPLETED",
        "PAID", "COMPLETED",
        "ISSUED", "REVOKED,REISSUED",
        "REJECTED", "DRAFT,IN_PROGRESS",
        "PRESENT", "EXCUSED",
        "ABSENT", "PRESENT,EXCUSED",
        "UNDER_REPAIR", "ACTIVE,INACTIVE,RETIRED",
        "DAMAGED", "ACTIVE,RETIRED",
        "LOST", "RETIRED"
    );

    private void validateRequiredColumns(String table, Map<String, ColumnDefinition> columns,
                                         Map<String,Object> values) {
        List<String> missing = columns.values().stream()
            .filter(ColumnDefinition::required)
            .map(ColumnDefinition::name)
            .filter(column -> !values.containsKey(column) || values.get(column) == null)
            .toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Required fields are missing for " + table + ": "
                + String.join(", ", missing));
        }
    }

    private Object validateValue(ColumnDefinition column, Object value) {
        if (value == null) {
            if (!column.nullable()) throw new IllegalArgumentException(column.name() + " is required");
            return null;
        }
        if (value instanceof Map<?,?> || value instanceof Collection<?>) {
            throw new IllegalArgumentException("Nested record values are not supported");
        }
        String type = column.dataType() == null ? "" : column.dataType().toLowerCase(Locale.ROOT);
        if (Set.of("char", "varchar", "tinytext", "text", "mediumtext", "longtext", "enum", "set").contains(type)) {
            if (!(value instanceof CharSequence)) {
                throw new IllegalArgumentException(column.name() + " must be text");
            }
            String text = value.toString();
            if (!column.nullable() && text.isBlank()) {
                throw new IllegalArgumentException(column.name() + " cannot be blank");
            }
            if (column.maxLength() != null && text.length() > column.maxLength()) {
                throw new IllegalArgumentException(column.name() + " exceeds " + column.maxLength() + " characters");
            }
            List<String> options = enumOptions(column);
            if (!options.isEmpty()) {
                return options.stream().filter(option -> option.equalsIgnoreCase(text)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(column.name() + " must be one of "
                        + String.join(", ", options)));
            }
            if (column.name().endsWith("_id") && column.maxLength() == 36) {
                return normalizeUuid(text, column.name());
            }
            return text;
        }
        if ("date".equals(type)) {
            try {
                return java.sql.Date.valueOf(value instanceof LocalDate date ? date : LocalDate.parse(value.toString()));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException(column.name() + " must be an ISO date (YYYY-MM-DD)");
            }
        }
        if (Set.of("timestamp", "datetime").contains(type)) {
            try {
                if (value instanceof Instant instant) return Timestamp.from(instant);
                String text = value.toString();
                try {
                    return Timestamp.from(OffsetDateTime.parse(text).toInstant());
                } catch (RuntimeException ignored) {
                    return Timestamp.valueOf(LocalDateTime.parse(text));
                }
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException(column.name() + " must be an ISO date-time");
            }
        }
        if (("tinyint".equals(type) && "tinyint(1)".equalsIgnoreCase(column.columnType()))
            || Set.of("boolean", "bool", "bit").contains(type)) {
            if (value instanceof Boolean) return value;
            if ("true".equalsIgnoreCase(value.toString()) || "false".equalsIgnoreCase(value.toString())) {
                return Boolean.valueOf(value.toString());
            }
            if ("0".equals(value.toString())) return false;
            if ("1".equals(value.toString())) return true;
            throw new IllegalArgumentException(column.name() + " must be true or false");
        }
        if (Set.of("tinyint", "smallint", "mediumint", "int", "integer", "bigint").contains(type)) {
            try {
                BigDecimal number = new BigDecimal(value.toString());
                long normalized = number.longValueExact();
                if (column.precision() != null && BigDecimal.valueOf(normalized).abs().precision() > column.precision()) {
                    throw new IllegalArgumentException(column.name() + " exceeds its numeric precision");
                }
                return normalized;
            } catch (NumberFormatException | ArithmeticException exception) {
                throw new IllegalArgumentException(column.name() + " must be a whole number");
            }
        }
        if (Set.of("decimal", "numeric", "float", "double").contains(type)) {
            try {
                BigDecimal number = new BigDecimal(value.toString());
                if (column.scale() != null && Math.max(number.scale(), 0) > column.scale()) {
                    throw new IllegalArgumentException(column.name() + " supports at most " + column.scale() + " decimal places");
                }
                if (column.precision() != null) {
                    int integerDigits = Math.max(number.precision() - number.scale(), 0);
                    int maximumIntegerDigits = column.precision() - (column.scale() == null ? 0 : column.scale());
                    if (integerDigits > maximumIntegerDigits || number.precision() > column.precision()) {
                        throw new IllegalArgumentException(column.name() + " exceeds its numeric precision");
                    }
                }
                return number;
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(column.name() + " must be numeric");
            }
        }
        if (Set.of("boolean", "bool").contains(type) || "bit".equals(type)
            || ("tinyint".equals(type) && "tinyint(1)".equalsIgnoreCase(column.columnType()))) {
            if (value instanceof Boolean) return value;
            if ("true".equalsIgnoreCase(value.toString()) || "false".equalsIgnoreCase(value.toString())) {
                return Boolean.valueOf(value.toString());
            }
            throw new IllegalArgumentException(column.name() + " must be true or false");
        }
        return value;
    }

    private String normalizeUuid(String value, String field) {
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(field + " must be a valid UUID");
        }
    }

    private void validateRelationships(String table, Map<String,Object> values, UUID institutionId) {
        Map<String, ReferenceTarget> targets = relationshipTargets(table);
        for (Map.Entry<String,Object> value : values.entrySet()) {
            ReferenceTarget target = targets.get(value.getKey());
            if (target == null || value.getValue() == null) continue;
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM `" + target.table()
                + "` WHERE `" + target.idColumn() + "` = ? AND institution_id = ?",
                Integer.class, value.getValue().toString(), institutionId.toString());
            if (count == null || count != 1) {
                throw new IllegalArgumentException(value.getKey() + " does not reference a record in this institution");
            }
        }
    }

    private Map<String, ReferenceTarget> relationshipTargets(String table) {
        Map<String, ReferenceTarget> targets = new HashMap<>();
        jdbc.query("""
            SELECT child.column_name, child.referenced_table_name, child.referenced_column_name,
                   EXISTS (
                       SELECT 1 FROM information_schema.columns target_column
                       WHERE target_column.table_schema = DATABASE()
                         AND target_column.table_name = child.referenced_table_name
                         AND target_column.column_name = 'institution_id'
                   ) AS target_is_tenant_scoped
            FROM information_schema.key_column_usage child
            WHERE child.table_schema = DATABASE() AND child.table_name = ?
              AND child.referenced_table_name IS NOT NULL AND child.column_name <> 'institution_id'
            """, result -> {
            String column = result.getString("column_name");
            String targetTable = result.getString("referenced_table_name");
            String targetColumn = result.getString("referenced_column_name");
            if (result.getBoolean("target_is_tenant_scoped")
                && isSafeIdentifier(column) && isSafeIdentifier(targetTable) && isSafeIdentifier(targetColumn)) {
                targets.put(column, new ReferenceTarget(targetTable, targetColumn));
            } else if (result.getBoolean("target_is_tenant_scoped")) {
                throw new IllegalStateException("Database relationship metadata contains an invalid identifier");
            }
        }, table);
        String prefix = table + ".";
        REFERENCE_TARGETS.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .forEach(entry -> targets.putIfAbsent(entry.getKey().substring(prefix.length()), entry.getValue()));
        return targets;
    }

    private boolean isSafeIdentifier(String identifier) {
        return identifier != null && identifier.matches("[a-z][a-z0-9_]{0,63}");
    }

    private void requireSearchLength(String search) {
        if (search != null && search.length() > 100) {
            throw new IllegalArgumentException("Search text must be 100 characters or fewer");
        }
    }

    private int referenceLabelPriority(String column) {
        return switch (column) {
            case "student_number", "staff_number", "code", "reference", "invoice_number" -> 0;
            case "name", "title", "first_name", "email" -> 1;
            case "last_name", "phone", "label" -> 2;
            default -> 3;
        };
    }

    private void validateBusinessRules(String table, Map<String,Object> values) {
        for (Map.Entry<String,Object> value : values.entrySet()) {
            if (value.getValue() instanceof BigDecimal amount
                && Set.of("rate", "credits", "amount", "estimated_amount", "gross_pay", "deductions",
                    "net_pay", "cost", "budget", "acquisition_cost", "previous_amount", "revised_amount")
                    .contains(value.getKey()) && amount.signum() < 0) {
                throw new IllegalArgumentException(value.getKey() + " cannot be negative");
            }
        }
        if (values.get("rate") instanceof BigDecimal rate && rate.signum() <= 0) {
            throw new IllegalArgumentException("rate must be greater than zero");
        }
        if (values.get("credits") instanceof BigDecimal credits && credits.signum() <= 0) {
            throw new IllegalArgumentException("credits must be greater than zero");
        }
        if (Set.of("payment_reconciliation_items", "financial_adjustment_requests",
                "refund_transactions", "budget_allocations", "supplier_quotations",
                "supplier_payments", "research_expenditure").contains(table)
            && values.get("amount") instanceof BigDecimal amount && amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
        if (values.get("from_currency") != null && values.get("to_currency") != null
            && values.get("from_currency").toString().equalsIgnoreCase(values.get("to_currency").toString())) {
            throw new IllegalArgumentException("An exchange rate must use two different currencies");
        }
        if (values.get("period_start") != null && values.get("period_end") != null
            && dateValue(values.get("period_start")).isAfter(dateValue(values.get("period_end")))) {
            throw new IllegalArgumentException("period_end must not precede period_start");
        }
        validateDatePair(values, "start_on", "end_on");
        validateDatePair(values, "effective_from", "effective_to");
        validateDatePair(values, "valid_from", "valid_until");
        if (values.get("from_department_id") != null && values.get("to_department_id") != null
            && values.get("from_department_id").equals(values.get("to_department_id"))) {
            throw new IllegalArgumentException("A staff transfer must change department");
        }
        if (values.get("gross_pay") instanceof BigDecimal gross
            && values.get("deductions") instanceof BigDecimal deductions
            && values.get("net_pay") instanceof BigDecimal net
            && gross.subtract(deductions).compareTo(net) != 0) {
            throw new IllegalArgumentException("net_pay must equal gross_pay minus deductions");
        }
        if ("payroll_records".equals(table)
            && values.get("deductions") instanceof BigDecimal deductions
            && values.get("gross_pay") instanceof BigDecimal gross && deductions.compareTo(gross) > 0) {
            throw new IllegalArgumentException("deductions cannot exceed gross_pay");
        }
        if ("corrective_action_plans".equals(table)
            && "COMPLETED".equals(values.get("status"))
            && (values.get("closure_evidence") == null || values.get("closure_evidence").toString().isBlank())) {
            throw new IllegalArgumentException("closure_evidence is required before completing a corrective action");
        }
        for (String column : List.of("capacity", "version_number", "attempt_number")) {
            if (values.get(column) instanceof Number number && number.longValue() <= 0) {
                throw new IllegalArgumentException(column + " must be greater than zero");
            }
        }
        if (values.get("attendance_count") instanceof Number count && count.longValue() < 0) {
            throw new IllegalArgumentException("attendance_count cannot be negative");
        }
    }

    private void validateStatusBusinessRules(String table, Map<String,Object> current, String status,
                                             UUID institutionId) {
        if ("COMPLETED".equals(status) && "corrective_action_plans".equals(table)) {
            Object evidence = valueIgnoreCase(current, "closure_evidence");
            if (evidence == null || evidence.toString().isBlank()) {
                throw new IllegalArgumentException("closure_evidence is required before completing a corrective action");
            }
        }

        if ("MATCHED".equals(status) && "payment_reconciliation_items".equals(table)
            && valueIgnoreCase(current, "matched_payment_id") == null) {
            throw new IllegalArgumentException("A matched payment must be selected before matching this reconciliation item");
        }
        if ("APPROVED".equals(status) && "payroll_periods".equals(table)) {
            Object periodId = valueIgnoreCase(current, "id");
            Integer approvals = jdbc.queryForObject("""
                SELECT COUNT(*) FROM payroll_approvals
                WHERE institution_id = ? AND payroll_period_id = ? AND decision = 'APPROVED'
                """, Integer.class, institutionId.toString(), String.valueOf(periodId));
            if (approvals == null || approvals == 0) {
                throw new IllegalArgumentException("At least one recorded payroll approval is required before approval");
            }
        }
    }

    private boolean isOriginalCreator(String table, UUID id, UUID institutionId, UUID actorId) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM audit_events
            WHERE institution_id = ? AND action = 'CREATE' AND resource = ?
              AND resource_id = ? AND actor_user_id = ?
            """, Integer.class, institutionId.toString(), table.toUpperCase(Locale.ROOT),
            id.toString(), actorId.toString());
        return count != null && count > 0;
    }

    private String documentNumber(String table) {
        String prefix = table.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "-");
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }

    private void validateDatePair(Map<String,Object> values, String startName, String endName) {
        if (values.get(startName) == null || values.get(endName) == null) return;
        if (dateValue(values.get(startName)).isAfter(dateValue(values.get(endName)))) {
            throw new IllegalArgumentException(endName + " must not precede " + startName);
        }
    }

    private LocalDate dateValue(Object value) {
        if (value instanceof java.sql.Date date) return date.toLocalDate();
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime().toLocalDate();
        return LocalDate.parse(value.toString());
    }

    private void setTimestampIfRequired(Map<String, ColumnDefinition> columns,
                                        Map<String,Object> values, String column) {
        ColumnDefinition definition = columns.get(column);
        if (definition != null && definition.required() && !values.containsKey(column)) {
            values.put(column, Instant.now());
        }
    }

    private String fieldType(ColumnDefinition column) {
        if (column.dataType() == null) return "text";
        String dataType = column.dataType().toLowerCase(Locale.ROOT);
        if (("tinyint".equals(dataType) && "tinyint(1)".equalsIgnoreCase(column.columnType()))
            || Set.of("boolean", "bool", "bit").contains(dataType)) {
            return "checkbox";
        }
        return switch (dataType) {
            case "date" -> "date";
            case "timestamp", "datetime" -> "datetime-local";
            case "decimal", "numeric", "float", "double", "tinyint", "smallint",
                 "mediumint", "int", "integer", "bigint" -> "number";
            case "boolean", "bool", "bit" -> "checkbox";
            case "text", "tinytext", "mediumtext", "longtext" -> "textarea";
            default -> "text";
        };
    }

    private List<String> enumOptions(ColumnDefinition column) {
        String definition = column.columnType();
        if (definition == null || !definition.regionMatches(true, 0, "enum(", 0, 5)
            || !definition.endsWith(")")) {
            return List.of();
        }
        List<String> options = new ArrayList<>();
        StringBuilder option = new StringBuilder();
        boolean quoted = false;
        for (int index = 5; index < definition.length() - 1; index++) {
            char current = definition.charAt(index);
            if (quoted && current == '\\' && index + 1 < definition.length() - 1) {
                option.append(definition.charAt(++index));
            } else if (current == '\'') {
                if (quoted && index + 1 < definition.length() - 1
                    && definition.charAt(index + 1) == '\'') {
                    option.append('\'');
                    index++;
                } else {
                    quoted = !quoted;
                    if (!quoted) {
                        options.add(option.toString());
                        option.setLength(0);
                    }
                }
            } else if (quoted) {
                option.append(current);
            }
        }
        return quoted ? List.of() : List.copyOf(options);
    }

    private String humanize(String value) {
        return Arrays.stream(value.split("_"))
            .map(word -> word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1))
            .collect(Collectors.joining(" "));
    }

    private String metadataString(Map<String,Object> row, String name) {
        Object value = metadataValue(row, name);
        return value == null ? null : value.toString();
    }

    private Object metadataValue(Map<String,Object> row, String name) {
        return row.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(name))
            .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    private Integer metadataInteger(Map<String,Object> row, String name) {
        Object value = metadataValue(row, name);
        return value instanceof Number number ? number.intValue() : null;
    }

    private boolean actorMatches(Map<String,Object> row, UUID actorId, String... columns) {
        for (String column : columns) {
            Object value = valueIgnoreCase(row, column);
            if (value != null && actorId.toString().equalsIgnoreCase(value.toString())) return true;
        }
        return false;
    }

    private Object valueIgnoreCase(Map<String,Object> values, String name) {
        return values.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(name))
            .map(Map.Entry::getValue).findFirst().orElse(null);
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

    private void setActorIfColumnExists(Map<String, ColumnDefinition> columns,
                                        Map<String,Object> values, String column, UUID actorId) {
        if (columns.containsKey(column)) values.put(column, actorId.toString());
    }

    private void setActorUpdate(Map<String, ColumnDefinition> columns,
                                StringBuilder sql, List<Object> parameters,
                                String status, UUID actorId) {
        String actorColumn = switch (status) {
            case "APPROVED" -> columns.containsKey("approved_by") ? "approved_by"
                : columns.containsKey("decided_by") ? "decided_by" : "approver_id";
            case "REJECTED" -> columns.containsKey("decided_by") ? "decided_by" : "approver_id";
            case "RESOLVED", "CLOSED", "COMPLETED" -> "resolved_by";
            case "IN_REVIEW", "UNDER_REVIEW" -> "reviewed_by";
            case "ISSUED" -> "issued_by";
            case "PAID" -> "processed_by";
            default -> "updated_by";
        };
        if (columns.containsKey(actorColumn)) {
            sql.append(", `").append(actorColumn).append("` = ?");
            parameters.add(actorId.toString());
        } else if (columns.containsKey("updated_by")) {
            sql.append(", `updated_by` = ?");
            parameters.add(actorId.toString());
        }
    }

    private void setStatusTimestamp(Map<String, ColumnDefinition> columns,
                                    StringBuilder sql, List<Object> parameters, String status) {
        String timestampColumn = switch (status) {
            case "APPROVED" -> "approved_at";
            case "REJECTED" -> "decided_at";
            case "RESOLVED", "CLOSED" -> "resolved_at";
            case "COMPLETED" -> columns.containsKey("completed_at") ? "completed_at" : "closed_at";
            case "IN_REVIEW", "UNDER_REVIEW" -> "reviewed_at";
            case "ISSUED" -> "issued_at";
            case "PAID" -> columns.containsKey("paid_at") ? "paid_at" : "processed_at";
            case "RETURNED" -> "returned_at";
            case "PRESENT", "ABSENT", "EXCUSED" -> "recorded_at";
            default -> null;
        };
        if ("decided_at".equals(timestampColumn) && columns.containsKey("decided_at")) {
            sql.append(", `decided_at` = ?");
            parameters.add(Instant.now());
        } else if (timestampColumn != null && columns.containsKey(timestampColumn)) {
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
