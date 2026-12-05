package com.server.TIMS.studentworkflows.api;

import com.server.TIMS.operations.application.TableWorkspaceService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/check5/student")
public class StudentCheck5Controller {
    private static final Set<String> TABLES = Set.of(
        "course_exemptions","results_remark_requests","academic_improvement_plans",
        "discontinuation_records","supplementary_examinations","student_return_requests");
    private final TableWorkspaceService service;

    public StudentCheck5Controller(TableWorkspaceService service) {
        this.service = service;
    }

    @GetMapping("/{table}/schema")
    @PreAuthorize("hasAnyAuthority('academics:read','registration:confirm','administration:manage')")
    public TableWorkspaceService.TableSchema schema(@PathVariable String table) {
        return service.describeSchema(table, TABLES);
    }

    @GetMapping("/{table}")
    @PreAuthorize("hasAnyAuthority('academics:read','registration:confirm','administration:manage')")
    public List<Map<String,Object>> list(@PathVariable String table) {
        return service.list(table, TABLES);
    }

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
    @PreAuthorize("hasAnyAuthority('academics:read','registration:confirm','administration:manage')")
    public String exportCsv(@PathVariable String table) {
        return service.exportCsv(table, TABLES);
    }
}
