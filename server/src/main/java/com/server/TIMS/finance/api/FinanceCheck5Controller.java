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

    @GetMapping("/{table}")
    @PreAuthorize("hasAuthority('finance:read')")
    public List<Map<String,Object>> list(@PathVariable String table) { return service.list(table, TABLES); }

    @PostMapping("/{table}")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> create(@PathVariable String table, @RequestBody Map<String,Object> request) {
        return service.create(table, TABLES, request);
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
