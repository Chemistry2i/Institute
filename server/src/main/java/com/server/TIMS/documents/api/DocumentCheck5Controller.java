package com.server.TIMS.documents.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/documents")
public class DocumentCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "application_acknowledgements","admission_letters","fee_assessment_documents",
        "student_invoice_documents","payment_receipt_documents","financial_statement_documents",
        "examination_permit_documents");
    private final TableWorkspaceService service;

    public DocumentCheck5Controller(TableWorkspaceService service) { this.service = service; }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAnyAuthority('documents:read','administration:read','administration:manage')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAnyAuthority('documents:read','administration:read','administration:manage')")
    public List<Map<String,Object>> list(@PathVariable String table) { return service.list(table, TABLES); }

    @PostMapping("/{table}")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> create(@PathVariable String table, @RequestBody Map<String,Object> request) {
        if (request == null) throw new IllegalArgumentException("A document record payload is required");
        return service.create(table, TABLES, request);
    }

    @PostMapping("/{table}/{id}/status")
    @PreAuthorize("hasAuthority('administration:manage')")
    public Map<String,Object> status(@PathVariable String table, @PathVariable UUID id,
                                     @RequestBody Map<String,Object> request) {
        return service.updateStatus(table, TABLES, id, request);
    }

    @GetMapping(value="/{table}/export", produces="text/csv")
    @PreAuthorize("hasAnyAuthority('documents:read','administration:read','administration:manage')")
    public String exportCsv(@PathVariable String table) { return service.exportCsv(table, TABLES); }
}
