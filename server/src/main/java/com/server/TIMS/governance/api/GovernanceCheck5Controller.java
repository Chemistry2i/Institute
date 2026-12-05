package com.server.TIMS.governance.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/governance")
public class GovernanceCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "meeting_agendas","meeting_attendees","meeting_minutes","meeting_resolutions","meeting_action_items",
        "policy_versions","risk_mitigation_actions","compliance_reviews","audit_findings","integration_logs",
        "asset_assignments");
    private final TableWorkspaceService service;

    public GovernanceCheck5Controller(TableWorkspaceService service) { this.service = service; }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAnyAuthority('governance:read','administration:read','administration:manage')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}/references/{field}")
    @PreAuthorize("hasAnyAuthority('governance:read','administration:read','administration:manage')")
    public List<TableWorkspaceService.ReferenceOption> references(@PathVariable String table,
        @PathVariable String field, @RequestParam(defaultValue = "") String search) {
        return service.referenceOptions(table, field, search, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAnyAuthority('governance:read','administration:read','administration:manage')")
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
    @PreAuthorize("hasAnyAuthority('governance:read','administration:read','administration:manage')")
    public String exportCsv(@PathVariable String table) { return service.exportCsv(table, TABLES); }
}
