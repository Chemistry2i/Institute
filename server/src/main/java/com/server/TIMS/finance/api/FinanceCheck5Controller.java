package com.server.TIMS.finance.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/finance")
public class FinanceCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "exchange_rates","payment_reconciliation_batches","payment_reconciliation_items",
        "financial_adjustment_requests","refund_transactions","budget_allocations","budget_revisions",
        "purchase_requests","procurement_plans","supplier_quotations","supplier_payments",
        "payroll_periods","payroll_records","payroll_approvals","payslips",
        "fee_assessment_documents","student_invoice_documents","payment_receipt_documents",
        "financial_statement_documents","application_acknowledgements","admission_letters",
        "examination_permit_documents");
    private final TableWorkspaceService service;

    public FinanceCheck5Controller(TableWorkspaceService service) { this.service = service; }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAuthority('finance:read')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}/references/{field}")
    @PreAuthorize("hasAuthority('finance:read')")
    public List<TableWorkspaceService.ReferenceOption> references(@PathVariable String table,
        @PathVariable String field, @RequestParam(defaultValue = "") String search) {
        return service.referenceOptions(table, field, search, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAuthority('finance:read')")
    public TableWorkspaceService.PageResult list(@PathVariable String table,
        @RequestParam(defaultValue = "") String search, @RequestParam(defaultValue = "") String status,
        @RequestParam(defaultValue = "") String sortBy, @RequestParam(defaultValue = "DESC") String sortDirection,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.search(table, TABLES, search, status, sortBy, sortDirection, page, size);
    }

    @PostMapping("/{table}")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> create(@PathVariable String table, @RequestBody Map<String,Object> request) {
        return service.create(table, TABLES, request);
    }

    @PutMapping("/{table}/{id}")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> update(@PathVariable String table, @PathVariable UUID id,
                                     @RequestBody Map<String,Object> request) {
        return service.update(table, TABLES, id, request);
    }

    @PostMapping("/{table}/{id}/status")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> status(@PathVariable String table, @PathVariable UUID id,
                                     @RequestBody Map<String,Object> request) {
        return service.updateStatus(table, TABLES, id, request);
    }

    @GetMapping(value="/{table}/export", produces="text/csv")
    @PreAuthorize("hasAuthority('finance:read')")
    public String exportCsv(@PathVariable String table) { return service.exportCsv(table, TABLES); }
}
