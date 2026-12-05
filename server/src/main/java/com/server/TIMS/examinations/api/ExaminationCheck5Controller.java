package com.server.TIMS.examinations.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/examinations")
public class ExaminationCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "examination_paper_versions","examination_moderations","examination_venues",
        "invigilation_assignments","invigilation_reports","quality_assurance_reviews",
        "quality_assurance_findings","corrective_action_plans","accreditation_reviews");
    private final TableWorkspaceService service;

    public ExaminationCheck5Controller(TableWorkspaceService service) { this.service = service; }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAuthority('examinations:read')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAuthority('examinations:read')")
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
    @PreAuthorize("hasAuthority('examinations:read')")
    public String exportCsv(@PathVariable String table) { return service.exportCsv(table, TABLES); }
}
