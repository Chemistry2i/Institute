package com.server.TIMS.reports.api;

import com.server.TIMS.reports.application.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/reports")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/institutional")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.Summary institutional(@RequestParam(required = false) UUID academicPeriodId,
                                            @RequestParam(required = false) String currency) {
        return service.summary(academicPeriodId, currency);
    }

    @GetMapping("/dashboard-options")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.DashboardOptions dashboardOptions() {
        return service.dashboardOptions();
    }
}
