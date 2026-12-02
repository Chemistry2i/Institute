package com.server.TIMS.operations.api;

import com.server.TIMS.operations.application.OperationalRecordService;
import com.server.TIMS.operations.domain.OperationalModule;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
public class OperationalController {
    private final OperationalRecordService service;

    public OperationalController(OperationalRecordService service) {
        this.service = service;
    }

    @PostMapping({"/admissions/applications", "/examinations/results", "/finance/transactions", "/library/items", "/hr/staff",
        "/accommodation/allocations", "/welfare/cases", "/communications/messages", "/scholarships/records",
        "/learning/records", "/internship/records", "/graduation/records", "/quality/records",
        "/procurement/records", "/reports/records", "/administration/records",
        "/scholarships/**", "/learning/**", "/internship/**", "/welfare/**", "/graduation/**",
        "/quality/**", "/procurement/**", "/communications/**", "/administration/**"})
    @PreAuthorize("hasAuthority('operations:write')")
    public OperationalDtos.Response create(@RequestBody @Valid OperationalDtos.CreateRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        return service.create(moduleFromPath(httpRequest.getRequestURI()), request);
    }

    @GetMapping({"/admissions/applications", "/examinations/results", "/finance/transactions", "/library/items", "/hr/staff",
        "/accommodation/allocations", "/welfare/cases", "/communications/messages", "/scholarships/records",
        "/learning/records", "/internship/records", "/graduation/records", "/quality/records",
        "/procurement/records", "/reports/records", "/administration/records",
        "/scholarships/**", "/learning/**", "/internship/**", "/welfare/**", "/graduation/**",
        "/quality/**", "/procurement/**", "/communications/**", "/administration/**"})
    @PreAuthorize("hasAuthority('operations:read')")
    public Page<OperationalDtos.Response> search(@RequestParam(required = false) String query, Pageable pageable, jakarta.servlet.http.HttpServletRequest httpRequest) {
        return service.search(moduleFromPath(httpRequest.getRequestURI()), query, pageable);
    }

    @PatchMapping("/operations/{id}/status")
    @PreAuthorize("hasAuthority('operations:write')")
    public OperationalDtos.Response changeStatus(@PathVariable UUID id, @RequestBody @Valid OperationalDtos.StatusRequest request) {
        return service.changeStatus(id, request.status());
    }

    @GetMapping("/reports/operational")
    @PreAuthorize("hasAuthority('reports:read')")
    public List<OperationalDtos.Summary> summaries() {
        return service.summaries();
    }

    private OperationalModule moduleFromPath(String path) {
        if (path.contains("admissions")) return OperationalModule.ADMISSIONS;
        if (path.contains("examinations")) return OperationalModule.EXAMINATIONS;
        if (path.contains("finance")) return OperationalModule.FINANCE;
        if (path.contains("library")) return OperationalModule.LIBRARY;
        if (path.contains("hr")) return OperationalModule.HUMAN_RESOURCES;
        if (path.contains("accommodation")) return OperationalModule.ACCOMMODATION;
        if (path.contains("welfare")) return OperationalModule.WELFARE;
        if (path.contains("scholarships")) return OperationalModule.SCHOLARSHIPS;
        if (path.contains("learning")) return OperationalModule.LEARNING;
        if (path.contains("internship")) return OperationalModule.INTERNSHIP;
        if (path.contains("graduation")) return OperationalModule.GRADUATION;
        if (path.contains("quality")) return OperationalModule.QUALITY;
        if (path.contains("procurement")) return OperationalModule.PROCUREMENT;
        if (path.contains("reports")) return OperationalModule.REPORTS;
        if (path.contains("administration")) return OperationalModule.ADMINISTRATION;
        return OperationalModule.COMMUNICATIONS;
    }
}
