package com.server.TIMS.reports.api;

import com.server.TIMS.reports.application.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/institutional")
    @PreAuthorize("hasAuthority('reports:read')")
    public ReportDtos.Summary institutional() {
        return service.summary();
    }
}
