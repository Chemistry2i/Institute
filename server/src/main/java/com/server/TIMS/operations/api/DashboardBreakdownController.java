package com.server.TIMS.operations.api;

import com.server.TIMS.operations.application.DashboardBreakdownService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/dashboard/breakdowns")
public class DashboardBreakdownController {

    private final DashboardBreakdownService service;

    public DashboardBreakdownController(DashboardBreakdownService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('dashboard:read', 'reports:read', 'administration:manage')")
    public DashboardBreakdownService.BreakdownResponse breakdown(
            @RequestParam String area,
            @RequestParam(required = false) UUID academicPeriodId) {
        return service.breakdown(area, academicPeriodId);
    }
}
