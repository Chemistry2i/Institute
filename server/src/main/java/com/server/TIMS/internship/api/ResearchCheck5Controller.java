package com.server.TIMS.internship.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/research")
public class ResearchCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "research_proposals","research_team_members","research_supervisors","research_ethics_approvals",
        "research_expenditure","research_progress_reports");
    private final TableWorkspaceService service;

    public ResearchCheck5Controller(TableWorkspaceService service) { this.service = service; }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAuthority('internship:read')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAuthority('internship:read')")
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
    @PreAuthorize("hasAuthority('internship:read')")
    public String exportCsv(@PathVariable String table) { return service.exportCsv(table, TABLES); }
}
